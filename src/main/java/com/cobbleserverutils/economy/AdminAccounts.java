package com.cobbleserverutils.economy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.time.Clock;
import java.util.*;

/** Local panel identities. Only salted password hashes are persisted. */
final class AdminAccounts {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int ITERATIONS = 600_000;
    private static final long SESSION_MS = 8 * 60 * 60 * 1000L;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path file;
    private final Clock clock;
    private Database database;
    private final Map<String,Session> sessions = new HashMap<>();
    private final Map<String,Attempts> attempts = new LinkedHashMap<>();
    static final class Database {
        String _help = "Manage accounts in the Accounts section. Passwords are salted PBKDF2-HMAC-SHA256 hashes. Do not enter plaintext here. This file is server-local; file edits require restart. Keep the environment token for recovery.";
        Map<String,User> users = new TreeMap<>();
    }
    static final class User {String salt,hash;int iterations=ITERATIONS;boolean enabled=true;String version;}
    record Session(String username,String version,long expires) {}
    record Attempts(long since,int failures) {}
    record Request(String action,String username,String password,Boolean enabled,String expected,String reason) {}
    record Login(String username,String password) {}
    record UserView(String username,boolean enabled) {}
    record View(List<UserView> users,String revision,String signedInAs,String scope,String message) {}
    static final class Denied extends RuntimeException {Denied(){super("Username or password is incorrect.");}}
    static final class Limited extends RuntimeException {Limited(){super("Too many sign-in attempts. Wait a minute before trying again.");}}

    AdminAccounts(Path config) throws Exception {this(config,Clock.systemUTC());}
    AdminAccounts(Path config,Clock clock) throws Exception {
        this.clock=clock;file=config.resolve("web-admin-users.json");
        if(Files.exists(file)){
            if(Files.size(file)>131072)throw new IllegalArgumentException("Admin account file is too large");
            database=JSON.fromJson(Files.readString(file),Database.class);
            if(database==null||database.users==null||database.users.size()>32)throw new IllegalArgumentException("Invalid admin account file");
            for(var entry:database.users.entrySet()){
                username(entry.getKey());var user=entry.getValue();
                if(user==null||user.iterations!=ITERATIONS||user.version==null||decode(user.salt).length!=16||decode(user.hash).length!=32)throw new IllegalArgumentException("Invalid admin password record");
            }
        }else{database=new Database();persist(database);}
    }
    synchronized boolean hasEnabled(){return database.users.values().stream().anyMatch(u->u.enabled);}

    synchronized Map<String,Object> login(Login login,String peer) throws Exception {
        long now=clock.millis();var bucket=attempts.get(peer);
        if(bucket!=null&&now-bucket.since<60_000&&bucket.failures>=5)throw new Limited();
        String name=login==null||login.username==null?"":login.username.strip().toLowerCase(Locale.ROOT);
        String password=login==null||login.password==null?"":login.password;
        var user=database.users.get(name);
        byte[] salt=user==null?new byte[16]:decode(user.salt);
        byte[] actual=derive(password.length()<=128?password:"",salt);
        boolean valid=MessageDigest.isEqual(actual,user==null?new byte[32]:decode(user.hash));Arrays.fill(actual,(byte)0);
        if(password.length()>128||user==null||!user.enabled||!valid){
            if(attempts.size()>=256&&!attempts.containsKey(peer))attempts.remove(attempts.keySet().iterator().next());
            attempts.put(peer,new Attempts(bucket==null||now-bucket.since>=60_000?now:bucket.since,bucket==null||now-bucket.since>=60_000?1:bucket.failures+1));
            throw new Denied();
        }
        attempts.remove(peer);
        sessions.entrySet().removeIf(e->e.getValue().expires<=now);
        if(sessions.size()>=256)throw new IllegalArgumentException("Too many active sessions. Sign out of another tab or wait for a session to expire.");
        String token="session_"+encode(random(32));
        sessions.put(digest(token),new Session(name,user.version,now+SESSION_MS));
        return Map.of("token",token,"username",name,"expiresAt",now+SESSION_MS);
    }
    synchronized String identity(String bearer){
        if(bearer==null||!bearer.startsWith("Bearer session_"))return null;
        String key=digest(bearer.substring(7));var session=sessions.get(key);if(session==null)return null;
        var user=database.users.get(session.username);
        if(clock.millis()>=session.expires||user==null||!user.enabled||!Objects.equals(user.version,session.version)){sessions.remove(key);return null;}
        return session.username;
    }
    synchronized void logout(String bearer){if(bearer!=null&&bearer.startsWith("Bearer session_"))sessions.remove(digest(bearer.substring(7)));}
    synchronized View run(Request request,String actor) throws Exception {
        if(request==null||request.action==null)throw new IllegalArgumentException("Choose an account action.");
        if(request.action.equals("LIST"))return view(actor,"");
        if(!Set.of("SAVE","DELETE").contains(request.action))throw new IllegalArgumentException("Unknown account action.");
        if(!Objects.equals(request.expected,revision()))throw new IllegalArgumentException("Admin accounts changed. Refresh the account list before saving.");
        if(request.reason==null||request.reason.isBlank()||request.reason.length()>160)throw new IllegalArgumentException("Enter an account-change reason (1–160 characters).");
        String name=username(request.username);
        var next=JSON.fromJson(JSON.toJson(database),Database.class);var user=next.users.get(name);
        if(request.action.equals("DELETE")){
            if(user==null)throw new IllegalArgumentException("Account does not exist.");next.users.remove(name);
        }else{
            if(user==null&&next.users.size()>=32)throw new IllegalArgumentException("Maximum 32 admin accounts.");
            boolean fresh=user==null;if(fresh)user=new User();
            if(fresh||request.password!=null&&!request.password.isEmpty()){
                String password=request.password;
                if(password==null||password.length()<12||password.length()>128)throw new IllegalArgumentException("Use a password with 12–128 characters.");
                byte[] salt=random(16);user.salt=encode(salt);user.hash=encode(derive(password,salt));
            }
            user.enabled=request.enabled==null||request.enabled;user.version=UUID.randomUUID().toString();next.users.put(name,user);
        }
        if(next.users.values().stream().noneMatch(u->u.enabled))throw new IllegalArgumentException("Keep at least one enabled admin account.");
        persist(next);database=next;sessions.entrySet().removeIf(e->e.getValue().username.equals(name));
        // Log the account/action only; credentials and hashes never enter the activity log.
        System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.INFO,"Panel account "+request.action+" for "+name+" by "+actor);
        try {
            var audit=file.resolveSibling("web-admin-security.jsonl");
            if(Files.exists(audit)&&Files.size(audit)>2_000_000)Files.move(audit,audit.resolveSibling("web-admin-security.previous.jsonl"),StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(audit,new Gson().toJson(Map.of("at",clock.millis(),"actor",actor,"account",name,"action",request.action,"reason",request.reason.strip()))+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        } catch(Exception e) {System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Account saved, but security activity could not be written",e);}
        return view(actor,"Account saved. Existing sessions for this account have been revoked.");
    }
    private View view(String actor,String message){return new View(database.users.entrySet().stream().map(e->new UserView(e.getKey(),e.getValue().enabled)).toList(),revision(),actor,"This server only",message);}
    private String revision(){return digest(JSON.toJson(database));}
    private void persist(Database value)throws Exception{Files.createDirectories(file.getParent());BankStore67.atomic(file,JSON.toJson(value)+"\n");}
    private static String username(String name){if(name==null||!name.strip().matches("[A-Za-z0-9_.-]{3,32}"))throw new IllegalArgumentException("Username: 3–32 letters, numbers, dots, underscores or hyphens.");return name.strip().toLowerCase(Locale.ROOT);}
    private static byte[] random(int count){var bytes=new byte[count];RANDOM.nextBytes(bytes);return bytes;}
    private static String encode(byte[] bytes){return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    private static byte[] decode(String text){return Base64.getUrlDecoder().decode(text);}
    private static String digest(String value){try{return encode(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    private static byte[] derive(String password,byte[] salt)throws Exception{
        var spec=new PBEKeySpec(password.toCharArray(),salt,ITERATIONS,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();}
    }
}
