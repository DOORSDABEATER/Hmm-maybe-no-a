package dev.doorsdabeater.axiomobile.io;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** Imports Sponge .schem, legacy .schematic, and Litematica .litematic files. */
public final class SchematicIO {
    private static final long MAX_VOLUME = 16_777_216L;
    private SchematicIO() {}

    public static SchematicData read(File file) throws IOException {
        String name = file.getName().toLowerCase(Locale.ROOT);
        Map<String,Object> root = NbtIO.read(file);
        if (name.endsWith(".litematic")) return readLitematic(root);
        if (name.endsWith(".schematic")) return readLegacy(root);
        if (name.endsWith(".schem")) return readSponge(root);
        // Detect by content when the extension is missing or unusual.
        if (root.containsKey("Regions")) return readLitematic(root);
        if (root.containsKey("Palette") || root.containsKey("Blocks")) return readSponge(root);
        throw new IOException("Unsupported schematic format. Expected .schem, .schematic, or .litematic");
    }

    private static SchematicData readSponge(Map<String,Object> root) throws IOException {
        Map<String,Object> data = compound(root.get("Schematic"));
        if (data == null) data = root;
        int w = number(data.get("Width"), -1), h = number(data.get("Height"), -1), l = number(data.get("Length"), -1);
        validateDimensions(w,h,l);
        Map<String,Object> blocks = compound(data.get("Blocks"));
        if (blocks == null) blocks = data;
        Map<String,Object> palette = compound(blocks.get("Palette"));
        if (palette == null) throw new IOException("Sponge schematic is missing Blocks.Palette");
        Object rawData = blocks.get("Data");
        if (!(rawData instanceof byte[] packed)) throw new IOException("Sponge schematic is missing Blocks.Data");
        String[] states = new String[palette.size()];
        for (Map.Entry<String,Object> e : palette.entrySet()) {
            int index = number(e.getValue(), -1);
            if (index < 0 || index >= states.length) throw new IOException("Invalid Sponge palette index");
            states[index] = e.getKey();
        }
        List<SchematicData.Block> out = new ArrayList<>();
        int cursor=0, volume=Math.toIntExact((long)w*h*l);
        for(int i=0;i<volume;i++) {
            int value=0, shift=0;
            while(true) {
                if(cursor>=packed.length || shift>28) throw new IOException("Truncated or invalid Sponge block data");
                int b=packed[cursor++] & 255;
                value |= (b & 127) << shift;
                if((b & 128)==0) break;
                shift += 7;
            }
            if(value<0 || value>=states.length || states[value]==null) throw new IOException("Sponge palette references missing state " + value);
            if(!"minecraft:air".equals(states[value])) out.add(blockAt(i,w,l,states[value]));
        }
        return new SchematicData(w,h,l,out,"Sponge .schem");
    }

    private static SchematicData readLegacy(Map<String,Object> root) throws IOException {
        Map<String,Object> data=compound(root.get("Schematic"));
        if(data==null)data=root;
        int w=number(data.get("Width"),-1), h=number(data.get("Height"),-1), l=number(data.get("Length"),-1);
        validateDimensions(w,h,l);
        Object raw=data.get("Blocks"), rawMeta=data.get("Data");
        if(!(raw instanceof byte[] ids) || !(rawMeta instanceof byte[] meta)) throw new IOException("Legacy schematic is missing Blocks or Data arrays");
        if(ids.length != (long)w*h*l || meta.length != ids.length) throw new IOException("Legacy schematic arrays do not match dimensions");
        byte[] add=data.get("AddBlocks") instanceof byte[] a ? a : null;
        List<SchematicData.Block> out=new ArrayList<>();
        for(int i=0;i<ids.length;i++) {
            int id=ids[i]&255;
            if(add!=null) {
                int nibble=(add[i>>1] >> ((i&1)*4)) & 15;
                id |= nibble << 8;
            }
            String state=legacyState(id,meta[i]&15);
            if(state!=null && !state.equals("minecraft:air")) out.add(blockAt(i,w,l,state));
        }
        return new SchematicData(w,h,l,out,"Legacy .schematic (classic ID map)");
    }

    private static SchematicData readLitematic(Map<String,Object> root) throws IOException {
        Map<String,Object> regions=compound(root.get("Regions"));
        if(regions==null || regions.isEmpty()) throw new IOException("Litematic file has no regions");
        record RegionData(int ox,int oy,int oz,int w,int h,int l,List<SchematicData.Block> blocks) {}
        List<RegionData> parsed=new ArrayList<>();
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,minZ=Integer.MAX_VALUE;
        int maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE,maxZ=Integer.MIN_VALUE;
        for(Map.Entry<String,Object> entry:regions.entrySet()) {
            Map<String,Object> r=compound(entry.getValue());
            if(r==null)continue;
            Map<String,Object> pos=compound(r.get("Position")), size=compound(r.get("Size"));
            if(pos==null||size==null)continue;
            int ox=number(pos.get("x"),0), oy=number(pos.get("y"),0), oz=number(pos.get("z"),0);
            int sx=number(size.get("x"),0), sy=number(size.get("y"),0), sz=number(size.get("z"),0);
            int w=Math.abs(sx),h=Math.abs(sy),l=Math.abs(sz);
            validateDimensions(w,h,l);
            int bx=sx<0?ox-w+1:ox, by=sy<0?oy-h+1:oy, bz=sz<0?oz-l+1:oz;
            Map<String,Object> paletteListHolder=Map.of("x",0);
            Object rawPalette=r.get("BlockStatePalette"), rawLongs=r.get("BlockStates");
            if(!(rawPalette instanceof List<?> palette) || !(rawLongs instanceof long[] packed)) throw new IOException("Litematic region is missing block palette/data");
            String[] states=new String[palette.size()];
            for(int i=0;i<palette.size();i++) states[i]=stateString(compound(palette.get(i)));
            int bits=Math.max(2,32-Integer.numberOfLeadingZeros(Math.max(1,states.length-1)));
            List<SchematicData.Block> local=new ArrayList<>();
            long volume=(long)w*h*l;
            if(volume>MAX_VOLUME)throw new IOException("Litematic region exceeds safety limit");
            for(int i=0;i<(int)volume;i++) {
                int paletteIndex=readPacked(packed,i,bits);
                if(paletteIndex<0||paletteIndex>=states.length)throw new IOException("Invalid Litematic palette index");
                String state=states[paletteIndex];
                if(state!=null&&!state.equals("minecraft:air")) {
                    int x=i%w, z=(i/w)%l, y=i/(w*l);
                    if(sx<0)x=w-1-x; if(sy<0)y=h-1-y; if(sz<0)z=l-1-z;
                    local.add(new SchematicData.Block(x,y,z,state));
                }
            }
            parsed.add(new RegionData(bx,by,bz,w,h,l,local));
            minX=Math.min(minX,bx);minY=Math.min(minY,by);minZ=Math.min(minZ,bz);
            maxX=Math.max(maxX,bx+w-1);maxY=Math.max(maxY,by+h-1);maxZ=Math.max(maxZ,bz+l-1);
        }
        if(parsed.isEmpty())throw new IOException("No readable Litematic regions found");
        int w=maxX-minX+1,h=maxY-minY+1,l=maxZ-minZ+1;
        validateDimensions(w,h,l);
        List<SchematicData.Block> out=new ArrayList<>();
        for(RegionData r:parsed) for(SchematicData.Block b:r.blocks())
            out.add(new SchematicData.Block(r.ox()-minX+b.x(),r.oy()-minY+b.y(),r.oz()-minZ+b.z(),b.state()));
        return new SchematicData(w,h,l,out,"Litematica .litematic");
    }

    private static int readPacked(long[] data,int index,int bits) throws IOException {
        long bit=(long)index*bits; int word=(int)(bit>>>6), offset=(int)(bit&63);
        if(word>=data.length)throw new IOException("Truncated Litematic block-state array");
        long value=data[word]>>>offset;
        if(offset+bits>64) {
            if(word+1>=data.length)throw new IOException("Truncated Litematic packed state");
            value |= data[word+1] << (64-offset);
        }
        return (int)(value & ((1L<<bits)-1));
    }

    private static SchematicData.Block blockAt(int index,int w,int l,String state) {
        int x=index%w,z=(index/w)%l,y=index/(w*l);
        return new SchematicData.Block(x,y,z,state);
    }

    private static String stateString(Map<String,Object> state) {
        if(state==null)return "minecraft:air";
        String name=state.get("Name") instanceof String s?s:"minecraft:air";
        Map<String,Object> props=compound(state.get("Properties"));
        if(props==null||props.isEmpty())return name;
        StringJoiner join=new StringJoiner(",",name+"[","]");
        props.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e->join.add(e.getKey()+"="+e.getValue()));
        return join.toString();
    }

    private static String legacyState(int id,int data) {
        return switch(id) {
            case 0 -> "minecraft:air"; case 1 -> "minecraft:stone"; case 2 -> "minecraft:grass_block";
            case 3 -> "minecraft:dirt"; case 4 -> "minecraft:cobblestone"; case 5 -> "minecraft:oak_planks";
            case 7 -> "minecraft:bedrock"; case 12 -> "minecraft:sand"; case 13 -> "minecraft:gravel";
            case 14 -> "minecraft:gold_ore"; case 15 -> "minecraft:iron_ore"; case 16 -> "minecraft:coal_ore";
            case 17 -> "minecraft:oak_log"; case 18 -> "minecraft:oak_leaves"; case 20 -> "minecraft:glass";
            case 21 -> "minecraft:lapis_ore"; case 24 -> "minecraft:sandstone"; case 35 -> "minecraft:white_wool";
            case 41 -> "minecraft:gold_block"; case 42 -> "minecraft:iron_block"; case 45 -> "minecraft:bricks";
            case 48 -> "minecraft:mossy_cobblestone"; case 49 -> "minecraft:obsidian"; case 56 -> "minecraft:diamond_ore";
            case 57 -> "minecraft:diamond_block"; case 58 -> "minecraft:crafting_table";
            default -> null;
        };
    }

    @SuppressWarnings("unchecked")
    private static Map<String,Object> compound(Object o) { return o instanceof Map<?,?> m?(Map<String,Object>)m:null; }
    private static int number(Object o,int fallback) { return o instanceof Number n?n.intValue():fallback; }
    private static void validateDimensions(int w,int h,int l) throws IOException {
        if(w<1||h<1||l<1||(long)w*h*l>MAX_VOLUME)throw new IOException("Invalid or oversized schematic dimensions: "+w+"x"+h+"x"+l);
    }
}
