package com.cipherdeck;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.GZIPInputStream;

/** Validates an imported rootfs tarball before the root process is allowed to extract it. */
public final class TarSafety {
    private TarSafety() {}

    public static String validateGzipTar(File archive) {
        try (InputStream in = new GZIPInputStream(new FileInputStream(archive))) {
            Set<String> symlinks = new HashSet<>();
            List<String> names = new ArrayList<>();
            byte[] header = new byte[512];
            String pendingLongName = null;
            String pendingLongLink = null;
            int count = 0;
            while (readBlock(in, header)) {
                if (allZero(header)) break;
                if (++count > 1_000_000) return "Archive rejected: too many entries.";
                long storedChecksum = parseOctal(header, 148, 8);
                long actualChecksum = 0;
                for (int i=0;i<512;i++) actualChecksum += (i>=148&&i<156) ? 32 : (header[i]&0xff);
                if (storedChecksum != actualChecksum) return "Archive rejected: invalid tar header checksum.";
                char type = (char)header[156];
                long size = parseOctal(header,124,12);
                if (size < 0 || size > (1L<<40)) return "Archive rejected: invalid entry size.";
                if (type=='x'||type=='g') return "Archive rejected: PAX extended records are not accepted by this importer.";
                if (type=='L'||type=='K') {
                    if (size > 8192) return "Archive rejected: extended path record is too large.";
                    byte[] longData = new byte[(int)size];
                    int read=0; while(read<longData.length){int n=in.read(longData,read,longData.length-read);if(n<0)return "Archive rejected: truncated extended path record.";read+=n;}
                    String value = new String(longData,StandardCharsets.UTF_8).replace("\0", "").trim();
                    if(type=='L') pendingLongName=value; else pendingLongLink=value;
                    long pad=(512-(size%512))%512;if(!skipFully(in,pad))return "Archive rejected: truncated extended path padding.";
                    continue;
                }
                boolean usedLongName = pendingLongName != null;
                String name = usedLongName ? pendingLongName : field(header,0,100);
                pendingLongName = null;
                String prefix = field(header,345,155);
                if (!prefix.isEmpty() && !usedLongName) name = prefix + "/" + name;
                String path = normalizeArchivePath(name);
                if (path == null) return "Archive rejected: absolute or parent-traversal path detected.";
                if (!(type==0||type=='0'||type=='7'||type=='5'||type=='2'||type=='1'))
                    return "Archive rejected: unsupported special file type " + (type==0?"regular":type) + ".";
                if (type=='2') {
                    String target = pendingLongLink != null ? pendingLongLink : field(header,157,100);
                    if (!safeLinkTarget(path,target)) return "Archive rejected: unsafe symbolic link target at " + path;
                    symlinks.add(path);
                }
                if (type=='1') {
                    String target = pendingLongLink != null ? pendingLongLink : field(header,157,100);
                    if (normalizeArchivePath(target)==null) return "Archive rejected: unsafe hard link target at " + path;
                }
                pendingLongLink = null;
                names.add(path);
                long toSkip = size + ((512 - (size % 512)) % 512);
                if (!skipFully(in,toSkip)) return "Archive rejected: truncated entry data.";
            }
            for (String name : names) {
                if (name.isEmpty()) continue;
                String[] parts = name.split("/");
                StringBuilder parent = new StringBuilder();
                for (int i=0;i<parts.length-1;i++) {
                    if (parent.length()>0) parent.append('/');
                    parent.append(parts[i]);
                    if (symlinks.contains(parent.toString()))
                        return "Archive rejected: an entry is nested beneath a symbolic link ("+name+").";
                }
            }
            return "OK";
        } catch (Exception e) {
            return "Archive validation failed: " + e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    private static boolean readBlock(InputStream in, byte[] block) throws Exception {
        int offset=0, n;
        while(offset<block.length && (n=in.read(block,offset,block.length-offset))!=-1) offset+=n;
        return offset==block.length;
    }
    private static boolean allZero(byte[] b){for(byte v:b)if(v!=0)return false;return true;}
    private static String field(byte[] b,int offset,int length){int end=offset;while(end<offset+length&&b[end]!=0)end++;return new String(b,offset,end-offset,StandardCharsets.UTF_8).trim();}
    private static long parseOctal(byte[] b,int offset,int length){
        long value=0;boolean seen=false;
        for(int i=offset;i<offset+length;i++){
            int c=b[i]&0xff;if(c==0||c==32){if(seen)break;continue;}
            if(c<'0'||c>'7')return -1;seen=true;value=(value<<3)+(c-'0');
        }
        return value;
    }
    private static String normalizeArchivePath(String raw){
        if(raw==null||raw.startsWith("/"))return null;
        String s=raw.replace('\\','/');
        while(s.startsWith("./"))s=s.substring(2);
        if(s.equals("."))return "";
        String[] parts=s.split("/");StringBuilder out=new StringBuilder();
        for(String p:parts){if(p.isEmpty()||p.equals("."))continue;if(p.equals(".."))return null;if(out.length()>0)out.append('/');out.append(p);}
        return out.toString();
    }
    private static boolean safeLinkTarget(String linkPath,String target){
        if(target==null||target.isEmpty())return false;
        if(target.startsWith("/"))return true; // Absolute links resolve inside the chroot at runtime.
        String parent="";int slash=linkPath.lastIndexOf('/');if(slash>=0)parent=linkPath.substring(0,slash);
        List<String> stack=new ArrayList<>();if(!parent.isEmpty())for(String p:parent.split("/"))stack.add(p);
        for(String p:target.split("/")){if(p.isEmpty()||p.equals("."))continue;if(p.equals("..")){if(stack.isEmpty())return false;stack.remove(stack.size()-1);}else stack.add(p);}
        return true;
    }
    private static boolean skipFully(InputStream in,long count)throws Exception{while(count>0){long skipped=in.skip(count);if(skipped>0){count-=skipped;continue;}if(in.read()==-1)return false;count--;}return true;}
}
