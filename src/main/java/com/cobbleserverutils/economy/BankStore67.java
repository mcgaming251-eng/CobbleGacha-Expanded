package com.cobbleserverutils.economy;
import java.nio.file.*;
import com.google.gson.Gson;
import com.cobbleserverutils.economy.ShopModel67.Wallet;
public final class BankStore67 {
    private static final Gson JSON=new Gson();
    public static Wallet read(Path path)throws Exception{
        if(!Files.exists(path))return new Wallet();Wallet w=JSON.fromJson(Files.readString(path),Wallet.class);
        if(w==null||w.wishstone<0||w.wishstone>1_000_000_000L||w.wishes<0||w.wishlight<0||w.wishprism<0||w.wishes>1_000_000_000L||w.wishlight>1_000_000_000L||w.wishprism>1_000_000_000L)throw new IllegalArgumentException("Invalid bank data");WishKind27.validate(w);return w;
    }
    public static void write(Path path,Wallet wallet)throws Exception{atomic(path,JSON.toJson(wallet));}
    public static void atomic(Path path,String json)throws Exception{
        Files.createDirectories(path.getParent());Path temp=Files.createTempFile(path.getParent(),"bank-",".tmp");
        try{Files.writeString(temp,json);try{Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
}
