import java.lang.classfile.*;
import java.lang.constant.*;
import java.lang.instrument.*;
import java.security.*;
import java.util.HexFormat;

public final class TorchOnly implements ClassFileTransformer {
    static final java.util.Map<String,String> versions=java.util.Map.of(
        "net/minecraft/client/renderer/fog/FogRenderer","00072f8079579e659b4ea421e2c5f761cac2b1ffcebe8658863f0f8071952294",
        "net/minecraft/client/renderer/entity/EntityRenderer","808e9431cd5dd9d042e4fc6a5394c8bd4cd9accd545bd2b8f701ba0561fd61ad",
        "net/minecraft/client/particle/Particle","8a81cda4aad5f54ea153fc35edb287166819b2d2809501359902c00fccf71798",
        "net/minecraft/client/gui/Hud","6d6582a42af119ab40eb8c99b686a6a0ec7ddebbda381f41fa6efb843a0dff74",
        "net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer","cd65aa0a0e075f1f7b5ece27931b110f477a5543eff2baee8f323d0e72f0de40"
    );
    public static final java.util.Set<String> loaded=java.util.concurrent.ConcurrentHashMap.newKeySet();
    public static void premain(String arg, Instrumentation inst) {
        inst.addTransformer(new TorchOnly());
    }
    public byte[] transform(ClassLoader cl,String name,Class<?> type,ProtectionDomain domain,byte[] data) {
        if(name==null || !versions.containsKey(name))return null;
        try {
            if(!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)).equals(versions.get(name))){
                System.out.println("[AlkonyLight] Unsupported version. Keeping vanilla lighting.");
                return null;
            }
            byte[] copy;
            // The checked 26.4.1 method stores partial ticks in slot 7, FogType in 9.
            ClassFile cf=ClassFile.of();
            var hook=MethodTypeDesc.ofDescriptor("(Lnet/minecraft/client/renderer/fog/FogData;Lnet/minecraft/client/Camera;FLnet/minecraft/world/level/material/FogType;)Lnet/minecraft/client/renderer/fog/FogData;");
            ClassDesc lamp=ClassDesc.of("TorchFrame");
            String method=switch(name.substring(name.lastIndexOf('/')+1)){
              case "EntityRenderer" -> "getPackedLightCoords";
              case "Particle" -> "getLightCoords";
              case "Hud" -> "extractSlot";
              case "FirstPersonHandsAndItemsRenderer" -> "submitHandsWithItems";
              default -> "setupFog";
            };
            int[] edits={0};
            copy=cf.transformClass(cf.parse(data), ClassTransform.transformingMethodBodies(
                m->m.methodName().equalsString(method), (b,e)->{
                    if(e instanceof Instruction ins) {
                        if(method.equals("extractSlot") && edits[0]==0) {
                            b.aload(1).iload(2).iload(3).aload(4).aload(5).invokestatic(lamp,"slot",
                                MethodTypeDesc.ofDescriptor("(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"));
                            edits[0]++;
                        } else if(ins.opcode()==Opcode.ARETURN && method.equals("setupFog")){
                            b.aload(1).fload(7).aload(9).invokestatic(lamp,"frame",hook);
                            edits[0]++;
                        } else if(ins.opcode()==Opcode.IRETURN && method.equals("getPackedLightCoords")){
                            b.aload(1).fload(2).invokestatic(lamp,"entityLight",MethodTypeDesc.ofDescriptor("(ILnet/minecraft/world/entity/Entity;F)I"));
                            edits[0]++;
                        } else if(ins.opcode()==Opcode.IRETURN && method.equals("getLightCoords")){
                            b.aload(0).invokestatic(lamp,"particleLight",MethodTypeDesc.ofDescriptor("(ILnet/minecraft/client/particle/Particle;)I"));
                            edits[0]++;
                        } else if(method.equals("submitHandsWithItems") && ins instanceof java.lang.classfile.instruction.FieldInstruction fi
                            && fi.opcode()==Opcode.GETFIELD && fi.name().equalsString("lightCoords")){
                            b.with(e);
                            b.invokestatic(lamp,"handLight",MethodTypeDesc.ofDescriptor("(I)I"));
                            edits[0]++;
                            return;
                        }
                    }
                    b.with(e);
                }));
            if(edits[0]==0) throw new IllegalStateException(method);
            loaded.add(name);
            System.out.println("[AlkonyLight] "+method+" "+edits[0]);
            return copy;
        }catch(Exception e){
            System.err.println("[AlkonyLight] Keeping vanilla lighting: "+e);
            return null;
        }
    }
}
