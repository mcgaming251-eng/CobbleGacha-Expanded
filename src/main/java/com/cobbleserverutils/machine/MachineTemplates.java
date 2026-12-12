package com.cobbleserverutils.machine;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Disk-backed templates, scoped to the owner; public/admin templates require an operator. */
public final class MachineTemplates {
    private static final Gson JSON=new Gson();
    private final Path root;
    public MachineTemplates(Path modConfig) {root=modConfig.resolve("machine-templates");}
    private Path path(UUID actor, boolean publicTemplate, boolean op, String name) {
        if(publicTemplate && !op)throw new SecurityException("Operator permission required for shared templates");
        if(name==null || !name.matches("[A-Za-z0-9_-]{1,48}"))throw new IllegalArgumentException("Template names may contain letters, digits, dashes and underscores");
        return root.resolve(publicTemplate?"shared":actor.toString()).resolve(name+".json");
    }
    public void save(UUID actor, boolean op, String pin, MachineLedger machine, String name, boolean shared) throws IOException {
        machine.requireEditor(actor,op,pin);
        saveAuthorized(actor,op,machine,name,shared);
    }
    void saveAuthorized(UUID actor, boolean op, MachineLedger machine, String name, boolean shared) throws IOException {
        Path target=path(actor,shared,op,name);Files.createDirectories(target.getParent());
        Path temporary=Files.createTempFile(target.getParent(),"template-",".tmp");
        try {
            Files.writeString(temporary,JSON.toJson(machine.template()));
            try {Files.move(temporary,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(temporary,target,StandardCopyOption.REPLACE_EXISTING);}
        }finally {Files.deleteIfExists(temporary);}
    }
    public MachineLedger load(UUID actor, boolean op, String name, boolean shared) throws IOException {
        // Shared templates may be read by everyone; only writes/deletes require OP.
        Path target=path(actor,shared,true,name);
        if(Files.size(target)>16_777_216)throw new IOException("Template is too large");
        MachineLedger value=JSON.fromJson(Files.readString(target),MachineLedger.class);
        if(value==null || value.rewards==null || value.rewards.size()>256)throw new IOException("Invalid machine template");
        return value.template();
    }
    public List<String> list(UUID actor, boolean shared) throws IOException {
        Path folder=root.resolve(shared?"shared":actor.toString());
        if(!Files.isDirectory(folder))return List.of();
        try(var paths=Files.list(folder)) {return paths.filter(p -> p.getFileName().toString().matches("[A-Za-z0-9_-]{1,48}\\.json")).map(p -> p.getFileName().toString().replaceFirst("\\.json$","")).sorted().toList();}
    }
    public void delete(UUID actor, boolean op, String name, boolean shared) throws IOException {Files.deleteIfExists(path(actor,shared,op,name));}
}
