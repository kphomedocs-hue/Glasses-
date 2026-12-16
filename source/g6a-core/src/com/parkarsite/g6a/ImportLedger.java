package com.parkarsite.g6a;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public final class ImportLedger {
    private final File file;
    private final LinkedHashMap<String,ImportRecord> committed=new LinkedHashMap<>();

    public ImportLedger(File root) throws IOException {
        if(!root.exists()&&!root.mkdirs()) throw new IOException("Cannot create root");
        if(Files.isSymbolicLink(root.toPath())||!root.isDirectory())throw new IOException("Invalid root");
        file=new File(root,".g6a_imported.tsv");
        try{load();}catch(IllegalArgumentException invalid){throw new IOException("Invalid ledger row",invalid);}
        recoverCommittedSidecars(root);
    }

    private void load() throws IOException {
        committed.clear();
        if(Files.isSymbolicLink(file.toPath()))throw new IOException("Unsafe ledger");
        if(Files.notExists(file.toPath()))return;
        for(String line:Files.readAllLines(file.toPath(),StandardCharsets.UTF_8)){
            if(line.isBlank()) continue;
            String[] p=line.split("\\t",-1);
            if(p.length!=7) throw new IOException("Invalid ledger row");
            if(!OpaqueIdentity.isOpaqueId(p[0])) throw new IOException("Non-opaque ledger identity");
            MediaKind kind=MediaKind.valueOf(p[1]);
            long bytes=Long.parseLong(p[3]);
            long first=Long.parseLong(p[4]);
            long complete=Long.parseLong(p[5]);
            if(!ImportRecord.COMMITTED.equals(p[6])) throw new IOException("Unexpected ledger status");
            ImportRecord record=new ImportRecord(p[0],kind,p[2],bytes,first,complete,p[6]);
            validate(record);
            if(committed.putIfAbsent(p[0],record)!=null)throw new IOException("Duplicate ledger identity");
        }
    }

    private void recoverCommittedSidecars(File root) throws IOException {
        File[] dayDirs=root.listFiles(File::isDirectory);
        if(dayDirs==null)throw new IOException("Cannot inspect root");
        for(File day:dayDirs){
            if(Files.isSymbolicLink(day.toPath()))throw new IOException("Unsafe archive directory");
            File[] sidecars=day.listFiles((d,n)->n.startsWith(".")&&n.endsWith(".source"));
            if(sidecars==null)throw new IOException("Cannot inspect directory");
            for(File sidecar:sidecars){
                String n=sidecar.getName();
                if(n.length()<=8||Files.isSymbolicLink(sidecar.toPath())||sidecar.length()>66)
                    throw new IOException("Invalid recovery sidecar");
                String finalName=n.substring(1,n.length()-".source".length());
                File finalFile=new File(day,finalName);
                if(!finalFile.isFile()||finalFile.length()<=0){
                    throw new IOException("Unresolved recovery sidecar");
                }
                String opaqueId=new String(Files.readAllBytes(sidecar.toPath()),StandardCharsets.UTF_8).trim();
                if(!OpaqueIdentity.isOpaqueId(opaqueId)) throw new IOException("Invalid recovery sidecar identity");
                ImportRecord known=committed.get(opaqueId);
                if(known!=null){
                    if(!known.localRelativePath().equals(day.getName()+"/"+finalName))
                        throw new IOException("Conflicting recovery sidecar");
                    continue;
                }
                MediaKind kind=kindFromName(finalName);
                String rel=day.getName()+"/"+finalName;
                ImportRecord r=new ImportRecord(opaqueId,kind,rel,finalFile.length(),finalFile.lastModified(),finalFile.lastModified(),ImportRecord.COMMITTED);
                commit(r);
            }
        }
    }

    private static MediaKind kindFromName(String name) throws IOException {
        String x=name.toLowerCase(Locale.ROOT);
        if(x.endsWith(".jpg"))return MediaKind.JPG;
        if(x.endsWith(".mp4"))return MediaKind.MP4;
        if(x.endsWith(".opus"))return MediaKind.OPUS;
        throw new IOException("Unsupported recovery extension");
    }

    public synchronized boolean contains(String opaqueId){
        return committed.containsKey(opaqueId);
    }

    private void validate(ImportRecord record)throws IOException{
        String relative=record.localRelativePath();
        if(relative==null||!relative.matches("\\d{4}-\\d{2}-\\d{2}/\\d{4,}\\.(jpg|mp4|opus)")
                ||kindFromName(relative)!=record.kind())throw new IOException("Invalid ledger path");
        try{java.time.LocalDate.parse(relative.substring(0,10));}
        catch(java.time.DateTimeException invalid){throw new IOException("Invalid ledger day",invalid);}
        File target=new File(file.getParentFile(),relative);
        if(Files.isSymbolicLink(target.getParentFile().toPath())||Files.isSymbolicLink(target.toPath())
                ||!target.isFile()||record.byteCount()<=0||target.length()!=record.byteCount())
            throw new IOException("Missing or inconsistent archive file");
        for(ImportRecord other:committed.values()){
            if(relative.equals(other.localRelativePath())&&!other.opaqueId().equals(record.opaqueId()))
                throw new IOException("Destination already claimed");
        }
    }

    public synchronized ImportRecord get(String opaqueId)throws IOException{
        ImportRecord record=committed.get(opaqueId);
        if(record!=null)validate(record);
        return record;
    }

    public synchronized int size(){ return committed.size(); }

    public synchronized void commit(ImportRecord r) throws IOException {
        if(!OpaqueIdentity.isOpaqueId(r.opaqueId())) throw new IOException("Identity must be opaque SHA-256");
        if(!ImportRecord.COMMITTED.equals(r.status())) throw new IOException("Only COMMITTED records may be persisted");
        if(r.localRelativePath()==null||r.localRelativePath().isBlank()||r.localRelativePath().contains("..")) throw new IOException("Unsafe relative path");
        if(r.byteCount()<=0) throw new IOException("Invalid byte count");
        validate(r);
        if(Files.isSymbolicLink(file.toPath()))throw new IOException("Unsafe ledger");
        ImportRecord existing=committed.get(r.opaqueId());
        if(existing!=null){
            if(!existing.equals(r))throw new IOException("Conflicting ledger identity");
            return;
        }
        String row=String.join("\t",
                r.opaqueId(),r.kind().name(),r.localRelativePath(),Long.toString(r.byteCount()),
                Long.toString(r.firstSeenEpochMs()),Long.toString(r.completedEpochMs()),r.status());
        try(FileOutputStream raw=new FileOutputStream(file,true);
            OutputStreamWriter writer=new OutputStreamWriter(raw,StandardCharsets.UTF_8);
            BufferedWriter out=new BufferedWriter(writer)){
            out.write(row); out.newLine(); out.flush(); raw.getFD().sync();
        }
        committed.put(r.opaqueId(),r);
    }
}
