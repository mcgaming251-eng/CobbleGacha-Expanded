import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Preserve both loaders' existing methods and wrap their normal gameplay entry points. */
public final class PatchNetworkSync implements Opcodes {
    private static final String PREFIX = "com/cobbleserverutils/";
    private static final Map<String, Set<String>> METHODS = Map.ofEntries(
        Map.entry("GachaLogic", Set.of("attemptPull")),
        Map.entry("PlayerDataStore", Set.of("get", "save")),
        Map.entry("quest/QuestTestService67", Set.of("record", "claim", "progress", "save")),
        Map.entry("banner/BannerTestRuntime", Set.of("isGuaranteed", "setGuaranteed", "maintenance")),
        Map.entry("banner/BannerEditorServerNet", Set.of("process", "sendDetail", "sendAutoConfig")),
        Map.entry("banner/AutoRotationHooks", Set.of("tick")),
        Map.entry("economy/Pity28", Set.of("settings")),
        Map.entry("economy/LuckStats53", Set.of("complete", "snapshot")),
        Map.entry("economy/WishTypes27", Set.of("sync")),
        Map.entry("economy/BankServer52", Set.of("knownNames")),
        Map.entry("banner/BackgroundStore39", Set.of("add", "catalog", "bytes", "contains"))
    );

    private static void addPreviewInput(ClassNode screen, String name, String descriptor, String hook, boolean drag) {
        var existing = screen.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(descriptor)).findFirst();
        var method = existing.orElseGet(() -> new MethodNode(ACC_PUBLIC, name, descriptor, null, null));
        var intercept = new InsnList();
        intercept.add(new VarInsnNode(ALOAD, 0));
        intercept.add(new VarInsnNode(ILOAD, 5));
        if (drag) intercept.add(new VarInsnNode(DLOAD, 6));
        intercept.add(new MethodInsnNode(INVOKESTATIC, PREFIX + "client/WishHud30", hook,
                drag ? "(Ljava/lang/Object;ID)Z" : "(Ljava/lang/Object;I)Z", false));
        var fallback = new LabelNode();
        intercept.add(new JumpInsnNode(IFEQ, fallback));
        intercept.add(new InsnNode(ICONST_1));
        intercept.add(new InsnNode(IRETURN));
        intercept.add(fallback);
        intercept.add(new FrameNode(F_SAME, 0, null, 0, null));
        method.instructions.insert(intercept);
        if (existing.isPresent()) return;
        method.instructions.add(new VarInsnNode(ALOAD, 0));
        method.instructions.add(new VarInsnNode(DLOAD, 1));
        method.instructions.add(new VarInsnNode(DLOAD, 3));
        method.instructions.add(new VarInsnNode(ILOAD, 5));
        if (drag) {
            method.instructions.add(new VarInsnNode(DLOAD, 6));
            method.instructions.add(new VarInsnNode(DLOAD, 8));
        }
        method.instructions.add(new MethodInsnNode(INVOKESPECIAL, screen.superName, name, descriptor, false));
        method.instructions.add(new InsnNode(IRETURN));
        screen.methods.add(method);
    }

    public static void main(String[] args) throws Exception {
        Path original = Path.of(args[0]);
        Path overlay = Path.of(args[1]);
        try (var jar = new ZipFile(original.toFile())) {
            var paths = new TreeSet<String>();
            for (String name : METHODS.keySet()) paths.add(PREFIX + name + ".class");
            for(String name:List.of("HomeCommands","RtpCommand","ServerUtils"))paths.add(PREFIX+name+".class");
            if (args.length == 2) paths.add(PREFIX + "GachaScreen.class");
            jar.stream().map(ZipEntry::getName)
                .filter(name -> name.startsWith(PREFIX + "banner/") && name.endsWith(".class"))
                .forEach(paths::add);
            jar.stream().map(ZipEntry::getName).filter(name->name.startsWith(PREFIX)&&name.endsWith(".class")&&permissionNode(name.substring(PREFIX.length(),name.length()-6))!=null).forEach(paths::add);
            for (String name : paths) {
                Path output = overlay.resolve(name);
                byte[] bytes;
                if (args.length == 2 && Files.exists(output)) bytes = Files.readAllBytes(output);
                else {
                    var entry = jar.getEntry(name);
                    if (entry == null) throw new IllegalStateException("Missing integration class " + name);
                    bytes = jar.getInputStream(entry).readAllBytes();
                }
                var node = new ClassNode();
                new ClassReader(bytes).accept(node, 0);
                var selected = METHODS.getOrDefault(node.name.substring(PREFIX.length()), Set.of());
                int wrapped = 0;
                if (node.name.equals(PREFIX + "GachaScreen")) {
                    addPreviewInput(node, "method_25403", "(DDIDD)Z", "dragPreview", true);
                    addPreviewInput(node, "method_25406", "(DDI)Z", "releasePreview", false);
                    wrapped += 2;
                }
                for (var method : new ArrayList<>(node.methods)) {
                    // Fabric's library export belongs outside the world's datapacks folder too, where Minecraft holds the file open.
                    if(node.name.equals(PREFIX+"banner/BackgroundStore39"))for(var instruction:method.instructions.toArray())
                        if(instruction instanceof LdcInsnNode text&&"datapacks/cobblegacha-background-library.zip".equals(text.cst))text.cst="data/cobblegacha-backgrounds/exports/cobblegacha-background-library.zip";
                    if(node.name.equals(PREFIX+"banner/BannerEditorServerNet")&&method.name.equals("process"))for(var instruction:method.instructions.toArray()){
                        if(instruction instanceof InvokeDynamicInsnNode dynamic)for(int i=0;i<dynamic.bsmArgs.length;i++)if(dynamic.bsmArgs[i] instanceof String value){String changed=value.replace("Created banner ","Created draft banner ").replace("Created copy ","Created draft copy ");if(changed.equals("Created \u0001"))changed="Created draft \u0001";if(!value.equals(changed)){dynamic.bsmArgs[i]=changed;wrapped++;}}
                    }
                    if(args.length==2 && node.name.equals(PREFIX+"banner/BannerEditorServerNet") && method.name.equals("sendSearch")){
                        for (var instruction:method.instructions.toArray()) {
                            if (!(instruction instanceof MethodInsnNode call) || !call.name.equals("allItemIds")
                                    || !call.desc.equals("()Ljava/util/List;")) continue;
                            var filter=new InsnList();
                            filter.add(new VarInsnNode(ALOAD,3));
                            filter.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"mode/CompanionRewards","filterItemSearch",
                                    "(Ljava/util/List;Ljava/lang/String;)Ljava/util/List;",false));
                            method.instructions.insert(call,filter);
                            wrapped++;
                        }
                    }
                    if(node.name.equals(PREFIX+"banner/BannerEditorServerNet")&&method.name.equals("appendToOrder")){
                        var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,0));hook.add(new VarInsnNode(ALOAD,1));hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/SchedulePolicy","markDraft","(Ljava/util/List;Ljava/lang/String;)V",false));method.instructions.insert(hook);wrapped++;
                    }
                    if(node.name.equals(PREFIX+"banner/BannerTestRuntime")){
                        if(method.name.equals("statusText")){method.instructions.clear();method.tryCatchBlocks.clear();if(method.localVariables!=null)method.localVariables.clear();method.instructions.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/SchedulePolicy","status","()Ljava/lang/String;",false));method.instructions.add(new InsnNode(ARETURN));wrapped++;}
                        if(method.name.equals("maintenance")){method.instructions.insert(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/SchedulePolicy","beforeMaintenance","()V",false));wrapped++;}
                        if(method.name.equals("startBanner")||method.name.equals("scheduleBanner")){
                            var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,0));boolean schedule=method.name.equals("scheduleBanner");if(schedule){hook.add(new VarInsnNode(LLOAD,1));hook.add(new VarInsnNode(LLOAD,3));}
                            hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/SchedulePolicy",schedule?"maySchedule":"mayStart",schedule?"(Ljava/lang/String;JJ)Z":"(Ljava/lang/String;)Z",false));var allowed=new LabelNode();hook.add(new JumpInsnNode(IFNE,allowed));hook.add(new InsnNode(ICONST_0));hook.add(new InsnNode(IRETURN));hook.add(allowed);hook.add(new FrameNode(F_SAME,0,null,0,null));method.instructions.insert(hook);wrapped++;
                        }
                        for(var instruction:method.instructions.toArray())if(instruction.getOpcode()==ICONST_3){
                            var previous=instruction.getPrevious();while(previous!=null&&previous.getOpcode()<0)previous=previous.getPrevious();
                            var next=instruction.getNext();while(next!=null&&next.getOpcode()<0)next=next.getNext();
                            if(previous instanceof MethodInsnNode size&&size.name.equals("size")&&size.desc.equals("()I")&&next instanceof JumpInsnNode jump&&jump.getOpcode()>=IF_ICMPEQ&&jump.getOpcode()<=IF_ICMPLE){method.instructions.set(instruction,new MethodInsnNode(INVOKESTATIC,PREFIX+"banner/AutoSchedulerSettings","getActiveSlots","()I",false));wrapped++;}
                        }
                    }
                    String permission=permissionNode(node.name.substring(PREFIX.length()));
                    if(permission!=null)for(var instruction:method.instructions.toArray())if(instruction instanceof MethodInsnNode call&&call.getOpcode()!=INVOKESTATIC&&Set.of("hasPermissions","hasPermission","method_5687","method_9259").contains(call.name)&&call.desc.equals("(I)Z")){
                        if(node.name.equals(PREFIX+"client/Gallery32")){
                            call.setOpcode(INVOKESTATIC);call.owner=PREFIX+"economy/ModPermissions";call.name="clientLevel";call.desc="(Ljava/lang/Object;I)Z";call.itf=false;
                        }else{
                            method.instructions.insertBefore(call,new LdcInsnNode(permission));call.setOpcode(INVOKESTATIC);call.owner=PREFIX+"economy/ModPermissions";call.name="check";call.desc="(Ljava/lang/Object;ILjava/lang/String;)Z";call.itf=false;
                        }
                        wrapped++;
                    }
                    if(Set.of(PREFIX+"banner/BannerAdminCommands",PREFIX+"banner/BannerEditorServerNet").contains(node.name)&&method.name.equals("hasAdmin")){
                        method.instructions.clear();method.tryCatchBlocks.clear();if(method.localVariables!=null)method.localVariables.clear();
                        method.instructions.add(new VarInsnNode(ALOAD,0));method.instructions.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"economy/ModPermissions","editor","(Ljava/lang/Object;)Z",false));method.instructions.add(new InsnNode(IRETURN));wrapped++;
                    }
                    if(node.name.equals(PREFIX+"banner/BannerAdminCommands")&&method.name.equals("literal"))for(var instruction:method.instructions.toArray())if(instruction.getOpcode()==ARETURN){
                        var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,0));hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/PermissionCommands","bannerNode","(Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;Ljava/lang/String;)Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;",false));method.instructions.insertBefore(instruction,hook);wrapped++;
                    }
                    if(node.name.equals(PREFIX+"economy/BankServer52")&&method.name.equals("command")){
                        var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,0));hook.add(new VarInsnNode(ILOAD,1));hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"economy/ModPermissions","bankCommand","(Ljava/lang/Object;Z)V",false));method.instructions.insert(hook);wrapped++;
                    }
                    if(node.name.equals(PREFIX+"GachaLogic")&&method.name.equals("attemptPull")){
                        for(var instruction:method.instructions.toArray())if(instruction instanceof MethodInsnNode call
                                && Set.of("java/util/List","java/util/ArrayList").contains(call.owner)&&call.name.equals("set")&&call.desc.equals("(ILjava/lang/Object;)Ljava/lang/Object;")){
                            call.setOpcode(INVOKESTATIC);call.owner=PREFIX+"machine/BannerTierRules";call.name="multiSet";call.desc="(Ljava/util/List;ILjava/lang/Object;)Ljava/lang/Object;";call.itf=false;
                        }
                    }
                    if(Set.of(PREFIX+"HomeCommands",PREFIX+"RtpCommand").contains(node.name)&&method.name.equals("register")&&method.desc.endsWith(")V")){
                        method.instructions.clear();method.tryCatchBlocks.clear();if(method.localVariables!=null)method.localVariables.clear();
                        method.instructions.add(new InsnNode(RETURN));wrapped++;
                    }
                    if(node.name.equals(PREFIX+"ServerUtils"))for(var instruction:method.instructions.toArray())if(instruction instanceof LdcInsnNode literal&&literal.cst instanceof String value&&value.contains("/sethome")&&value.contains("/rtp")){
                        literal.cst="CobbleGacha Expanded initialized: banners, wishes and admin tools.";wrapped++;
                    }
                    if (node.name.equals(PREFIX+"banner/BannerDirectHooks")) {
                        if (args.length == 2 && method.name.equals("drawFeaturedPortraits")
                                && method.desc.equals("(Lnet/minecraft/class_332;IIIIII)V")) {
                            var header = new InsnList();
                            var originalDraw = new LabelNode();
                            header.add(new VarInsnNode(ALOAD, 0));
                            for (int i = 1; i <= 4; i++) header.add(new VarInsnNode(ILOAD, i));
                            header.add(new MethodInsnNode(INVOKESTATIC, PREFIX+"client/WishHud30", "legacyFeatured",
                                "(Ljava/lang/Object;IIII)Z", false));
                            header.add(new JumpInsnNode(IFEQ, originalDraw));
                            header.add(new InsnNode(RETURN));
                            header.add(originalDraw);
                            header.add(new FrameNode(F_SAME, 0, null, 0, null));
                            method.instructions.insert(header);
                            wrapped++;
                        }
                        for (var instruction : method.instructions.toArray()) {
                            if (instruction instanceof InvokeDynamicInsnNode dynamic) {
                                for (int i = 0; i < dynamic.bsmArgs.length; i++) {
                                    if (dynamic.bsmArgs[i] instanceof String text && text.contains(" POKEMON + RATES")) {
                                        dynamic.bsmArgs[i] = text.replace(" POKEMON + RATES", " REWARDS");
                                        wrapped++;
                                    }
                                }
                            }
                            if (!(instruction instanceof LdcInsnNode literal) || !(literal.cst instanceof String label)) continue;
                            String replacement = switch (label) {
                                case "VIEW POKEMON + RATES" -> "VIEW REWARDS";
                                case "TIER RATE SHOWN - INDIVIDUAL POKEMON ODDS BELOW" -> "TIER AND INDIVIDUAL REWARD ODDS";
                                case "COMMON TIER IS ITEM ONLY - RARE+ POKEMON BELOW" -> "SERVER CONFIGURED POOL - SERVER CALCULATED RATES";
                                case "SYNCING POKEMON POOLS FROM SERVER..." -> "SYNCING REWARDS FROM SERVER...";
                                default -> label.replace(" POKEMON + RATES", " REWARDS");
                            };
                            if (!replacement.equals(label)) { literal.cst = replacement; wrapped++; }
                        }
                    }
                    if (node.name.equals(PREFIX+"banner/BannerPoolServerNet") && method.name.equals("appendCustomTier")) {
                        var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,1));hook.add(new VarInsnNode(ILOAD,2));hook.add(new VarInsnNode(DLOAD,4));hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/BannerTuning","poolChance","(Ljava/lang/Object;ID)D",false));hook.add(new VarInsnNode(DSTORE,4));method.instructions.insert(hook);wrapped++;
                    }
                    if (node.name.equals(PREFIX+"banner/BannerPoolServerNet") && method.name.equals("appendTier")) {
                        int slot=method.maxLocals;var hook=new InsnList();hook.add(new VarInsnNode(ALOAD,1));hook.add(new VarInsnNode(ILOAD,2));hook.add(new VarInsnNode(DLOAD,4));hook.add(new VarInsnNode(DLOAD,6));hook.add(new MethodInsnNode(INVOKESTATIC,PREFIX+"machine/BannerTuning","poolTier","(Ljava/lang/Object;IDD)[D",false));hook.add(new VarInsnNode(ASTORE,slot));hook.add(new VarInsnNode(ALOAD,slot));hook.add(new InsnNode(ICONST_0));hook.add(new InsnNode(DALOAD));hook.add(new VarInsnNode(DSTORE,4));hook.add(new VarInsnNode(ALOAD,slot));hook.add(new InsnNode(ICONST_1));hook.add(new InsnNode(DALOAD));hook.add(new VarInsnNode(DSTORE,6));method.instructions.insert(hook);method.maxLocals++;wrapped++;
                    }
                    if (selected.contains(method.name)) {
                        if ((method.access & (ACC_ABSTRACT | ACC_NATIVE)) != 0) {
                            throw new IllegalStateException("Cannot wrap " + node.name + "." + method.name);
                        }
                        String oldName = method.name;
                        method.name = "$network$" + oldName;
                        node.methods.add(wrapper(node.name, method, oldName));
                        wrapped++;
                    }
                    if (node.name.startsWith(PREFIX + "banner/") || node.name.equals(PREFIX + "economy/Pity28")) {
                        for (var instruction : method.instructions.toArray()) {
                            if (instruction instanceof MethodInsnNode call && call.getOpcode() == INVOKESTATIC
                                    && call.owner.equals("java/nio/file/Files")
                                    && Set.of("move", "newOutputStream", "write").contains(call.name)
                                    && (call.name.equals("move") || call.name.equals("newOutputStream")
                                        || call.desc.startsWith("(Ljava/nio/file/Path;Ljava/lang/Iterable;Ljava/nio/charset/Charset;"))) {
                                call.owner = PREFIX + "economy/NetworkFiles";
                                wrapped++;
                            }
                        }
                    }
                }
                if (METHODS.containsKey(node.name.substring(PREFIX.length())) && wrapped == 0) {
                    throw new IllegalStateException("No network entry points found in " + node.name);
                }
                if (wrapped > 0) {
                    var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                    node.accept(writer);
                    Files.createDirectories(output.getParent());
                    Files.write(output, writer.toByteArray());
                }
            }
        }
        if (args.length == 3) {
            Path destination = Path.of(args[2]);
            Path temporary = Files.createTempFile(destination.getParent(), "network-build-", ".jar");
            try {
                try (var before = new ZipFile(original.toFile());
                     var after = new ZipOutputStream(Files.newOutputStream(temporary))) {
                    for (var entry : Collections.list(before.entries())) {
                        var copy = new ZipEntry(entry.getName());
                        copy.setTime(entry.getTime());
                        after.putNextEntry(copy);
                        Path replacement = overlay.resolve(entry.getName());
                        if (!entry.isDirectory() && Files.isRegularFile(replacement)) Files.copy(replacement, after);
                        else if (!entry.isDirectory()) before.getInputStream(entry).transferTo(after);
                        after.closeEntry();
                    }
                }
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            } finally { Files.deleteIfExists(temporary); }
        }
    }

    private static String permissionNode(String name){
        if(name.endsWith(".class"))name=name.substring(0,name.length()-6);
        return switch(name){
            case "economy/WishTypes27"->"editor";
            case "economy/Economy67"->"shop.edit";
            case "economy/BankServer52"->"bank";
            case "economy/Pity28"->"pity.edit";
            case "quest/QuestTestService67"->"quests.edit";
            case "loot/ChestLootServer55"->"loot.edit";
            case "banner/BackgroundServer39"->"banners.backgrounds";
            case "banner/BannerPoolRepair54"->"banners.edit";
            case "machine/BannerTuning"->"banners.balance";
            case "machine/MachineService","machine/MachineAdmin","machine/MachineCopies"->"machines.manage";
            case "client/Gallery32"->"editor";
            default->null;
        };
    }

    private static MethodNode wrapper(String owner, MethodNode original, String name) {
        var method = new MethodNode(original.access, name, original.desc, original.signature,
            original.exceptions.toArray(String[]::new));
        var code = method.instructions;
        code.add(new LdcInsnNode(Type.getObjectType(owner)));
        boolean isStatic = (method.access & ACC_STATIC) != 0;
        code.add(isStatic ? new InsnNode(ACONST_NULL) : new VarInsnNode(ALOAD, 0));
        code.add(new LdcInsnNode(name));
        Type[] args = Type.getArgumentTypes(original.desc);
        code.add(new LdcInsnNode(args.length));
        code.add(new TypeInsnNode(ANEWARRAY, "java/lang/Object"));
        int slot = isStatic ? 0 : 1;
        for (int index = 0; index < args.length; index++) {
            code.add(new InsnNode(DUP));
            code.add(new LdcInsnNode(index));
            Type type = args[index];
            code.add(new VarInsnNode(type.getOpcode(ILOAD), slot));
            slot += type.getSize();
            box(code, type);
            code.add(new InsnNode(AASTORE));
        }
        code.add(new MethodInsnNode(INVOKESTATIC, PREFIX + "economy/NetworkHooks", "invoke",
            "(Ljava/lang/Class;Ljava/lang/Object;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;", false));
        Type result = Type.getReturnType(original.desc);
        if (result.getSort() == Type.VOID) {
            code.add(new InsnNode(POP));
            code.add(new InsnNode(RETURN));
        } else if (result.getSort() == Type.OBJECT || result.getSort() == Type.ARRAY) {
            code.add(new TypeInsnNode(CHECKCAST, result.getInternalName()));
            code.add(new InsnNode(ARETURN));
        } else {
            String boxed = boxed(result);
            code.add(new TypeInsnNode(CHECKCAST, boxed));
            code.add(new MethodInsnNode(INVOKEVIRTUAL, boxed, result.getClassName() + "Value", "()" + result, false));
            code.add(new InsnNode(result.getOpcode(IRETURN)));
        }
        return method;
    }

    private static String boxed(Type type) {
        return switch (type.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.BYTE -> "java/lang/Byte";
            case Type.CHAR -> "java/lang/Character";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> throw new IllegalArgumentException(type.toString());
        };
    }

    private static void box(InsnList code, Type type) {
        if (type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY) return;
        String boxed = boxed(type);
        code.add(new MethodInsnNode(INVOKESTATIC, boxed, "valueOf", "(" + type + ")L" + boxed + ";", false));
    }
}
