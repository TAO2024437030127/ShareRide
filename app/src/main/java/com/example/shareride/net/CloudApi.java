package com.example.shareride.net;

import com.example.shareride.db.Repository;
import com.example.shareride.model.Ride;
import com.example.shareride.model.User;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CloudApi {
    private static final int TIMEOUT=8000;
    private static final ExecutorService POOL=Executors.newFixedThreadPool(2);
    public static final String USER_TABLE="ShareRideUser";

    /** HTTP answer from the server: retrying another domain would only hide the real cause. */
    public static class HttpException extends IOException {
        public final int status;
        public final int code;

        HttpException(int status,int code,String message) {
            super(message);
            this.status=status;
            this.code=code;
        }
    }

    /** Result of a connection test, used by the Cloud settings screen. */
    public static class VerifyResult {
        public final String host;
        public final String table;
        public final int sampleCount;

        VerifyResult(String host,String table,int sampleCount) {
            this.host=host;
            this.table=table;
            this.sampleCount=sampleCount;
        }
    }

    public static void runAsync(Runnable task) {
        POOL.execute(task);
    }

    /**
     * Checks domain + keys against the real data table. The old version only asked for the
     * server timestamp, which needs no credentials, so a wrong key looked like "connected".
     */
    public static VerifyResult verify(CloudConfig config) throws IOException {
        String host=normalize(config.getHost());
        JSONObject payload=request("GET",config,"/1/classes/"+config.getTable()+"?limit=1",null,host);
        JSONArray array=payload.optJSONArray("results");
        int count=array==null?0:array.length();
        return new VerifyResult(normalize(config.getHost()),config.getTable(),count);
    }

    public static JSONObject ping(CloudConfig config) throws IOException {
        verify(config);
        return new JSONObject();
    }

    public static List<Ride> fetchRides(CloudConfig config) throws IOException {
        JSONObject payload=request("GET",config,"/1/classes/"+config.getTable()+"?limit=200&order=-createdAt",null,null);
        List<Ride> rides=new ArrayList<>();
        JSONArray array=payload.optJSONArray("results");
        if(array==null){
            return rides;
        }
        for(int i=0;i<array.length();i++){
            JSONObject item=array.optJSONObject(i);
            if(item!=null){
                Ride ride=toRide(item);
                if(Ride.STATUS_CANCELLED.equals(ride.status)||Ride.STATUS_COMPLETED.equals(ride.status)){
                    continue;
                }
                rides.add(ride);
            }
        }
        return rides;
    }

    public static String createRide(CloudConfig config,Ride ride) throws IOException {
        JSONObject body=new JSONObject();
        try{
            body.put("fromPlace",ride.fromPlace);
            body.put("toPlace",ride.toPlace);
            body.put("departDate",ride.departDate);
            body.put("departTime",ride.departTime);
            body.put("seats",ride.seats);
            body.put("owner",ride.ownerName==null?"":ride.ownerName);
            body.put("ownerAccount",ride.ownerAccount==null?"":ride.ownerAccount);
            body.put("note",ride.note==null?"":ride.note);
            body.put("status",Ride.STATUS_OPEN);
            body.put("members",new JSONArray());
            body.put("memberCount",0);
        }catch(Exception e){
            throw new IOException("invalid ride payload");
        }
        JSONObject result=request("POST",config,"/1/classes/"+config.getTable(),body,null);
        String objectId=result.optString("objectId","");
        if(objectId.isEmpty()){
            throw new IOException("The cloud did not return an objectId");
        }
        return objectId;
    }

    /**
     * Uploads every local ride that never reached the cloud (published offline, or a previous
     * upload failed). Without this the row stayed local forever and never appeared elsewhere.
     */
    public static int uploadPending(CloudConfig config,Repository repository) throws IOException {
        List<Ride> pending=repository.queryPendingUploadRides();
        int uploaded=0;
        for(Ride ride:pending){
            try{
                String remoteId=createRide(config,ride);
                repository.updateRemoteId(ride.id,remoteId);
                uploaded++;
            }catch(HttpException e){
                if(e.status==400||e.status==401||e.status==403){
                    throw e;
                }
            }catch(IOException ignored){
            }
        }
        return uploaded;
    }

    /** Looks up a single account field, e.g. username or studentId. Returns null when absent. */
    public static JSONObject findUser(CloudConfig config,String field,String value) throws IOException {
        JSONObject where=new JSONObject();
        try{
            where.put(field,value);
        }catch(Exception e){
            throw new IOException("invalid user query");
        }
        String encoded=URLEncoder.encode(where.toString(),"UTF-8");
        JSONObject payload=request("GET",config,"/1/classes/"+USER_TABLE+"?where="+encoded+"&limit=1",null,null);
        JSONArray array=payload.optJSONArray("results");
        if(array==null||array.length()==0){
            return null;
        }
        return array.optJSONObject(0);
    }

    public static String createUser(CloudConfig config,User user) throws IOException {
        JSONObject result=request("POST",config,"/1/classes/"+USER_TABLE,userPayload(user),null);
        String objectId=result.optString("objectId","");
        if(objectId.isEmpty()){
            throw new IOException("The cloud did not return an objectId");
        }
        return objectId;
    }

    public static void updateUser(CloudConfig config,String objectId,User user) throws IOException {
        if(objectId==null||objectId.isEmpty()){
            return;
        }
        request("PUT",config,"/1/classes/"+USER_TABLE+"/"+objectId,userPayload(user),null);
    }

    private static JSONObject userPayload(User user) throws IOException {
        JSONObject body=new JSONObject();
        try{
            body.put("username",user.username==null?"":user.username);
            body.put("password",user.password==null?"":user.password);
            body.put("salt",user.salt==null?"":user.salt);
            body.put("name",user.name==null?"":user.name);
            body.put("studentId",user.studentId==null?"":user.studentId);
            body.put("phone",user.phone==null?"":user.phone);
        }catch(Exception e){
            throw new IOException("invalid user payload");
        }
        return body;
    }

    public static User toUser(JSONObject item) {
        User user=new User();
        user.remoteId=item.optString("objectId","");
        user.username=item.optString("username","");
        user.password=item.optString("password","");
        user.salt=item.optString("salt","");
        user.name=item.optString("name","");
        user.studentId=item.optString("studentId","");
        user.phone=item.optString("phone","");
        return user;
    }

    /** Uploads accounts that were registered before user sync existed or while offline. */
    public static int uploadPendingUsers(CloudConfig config,Repository repository) throws IOException {
        int uploaded=0;
        for(User user:repository.queryPendingUploadUsers()){
            try{
                JSONObject existing=findUser(config,"username",user.username);
                if(existing!=null){
                    repository.updateUserRemoteId(user.id,existing.optString("objectId",""));
                    continue;
                }
                String remoteId=createUser(config,user);
                repository.updateUserRemoteId(user.id,remoteId);
                uploaded++;
            }catch(HttpException e){
                if(e.status==400||e.status==401||e.status==403){
                    throw e;
                }
            }catch(IOException ignored){
            }
        }
        return uploaded;
    }

    public static void joinRide(CloudConfig config,String objectId,String user) throws IOException {
        JSONObject ride=request("GET",config,"/1/classes/"+config.getTable()+"/"+objectId,null,null);
        List<String> members=readMembers(ride);
        int seats=ride.optInt("seats",1);
        String status=ride.optString("status",Ride.STATUS_OPEN);
        String ownerAccount=ride.optString("ownerAccount","");
        String ownerName=ride.optString("owner","");
        if(ownerAccount.equalsIgnoreCase(user)||ownerName.equalsIgnoreCase(user)){
            throw new IOException("This is your own ride");
        }
        if(Ride.STATUS_CANCELLED.equals(status)||Ride.STATUS_COMPLETED.equals(status)){
            throw new IOException("Ride closed");
        }
        if(members.contains(user)){
            throw new IOException("Already joined");
        }
        if(members.size()>=seats){
            throw new IOException("Ride full");
        }
        members.add(user);
        updateMembers(config,objectId,members,seats);
    }

    public static void deleteRide(CloudConfig config,String objectId,String user) throws IOException {
        JSONObject ride=request("GET",config,"/1/classes/"+config.getTable()+"/"+objectId,null,null);
        String ownerAccount=ride.optString("ownerAccount","");
        String ownerName=ride.optString("owner","");
        if(!ownerAccount.equalsIgnoreCase(user)&&!ownerName.equalsIgnoreCase(user)){
            throw new IOException("Only the owner can delete this invite");
        }
        request("DELETE",config,"/1/classes/"+config.getTable()+"/"+objectId,null,null);
    }

    public static void leaveRide(CloudConfig config,String objectId,String user) throws IOException {
        JSONObject ride=request("GET",config,"/1/classes/"+config.getTable()+"/"+objectId,null,null);
        List<String> members=readMembers(ride);
        int seats=ride.optInt("seats",1);
        if(!members.contains(user)){
            throw new IOException("Not in this ride");
        }
        members.remove(user);
        updateMembers(config,objectId,members,seats);
    }

    private static void updateMembers(CloudConfig config,String objectId,List<String> members,int seats) throws IOException {
        JSONObject body=new JSONObject();
        try{
            JSONArray array=new JSONArray();
            for(String item:members){
                array.put(item);
            }
            body.put("members",array);
            body.put("memberCount",members.size());
            body.put("status",members.size()>=seats?Ride.STATUS_FULL:Ride.STATUS_OPEN);
        }catch(Exception e){
            throw new IOException("invalid payload");
        }
        request("PUT",config,"/1/classes/"+config.getTable()+"/"+objectId,body,null);
    }

    private static List<String> readMembers(JSONObject ride) {
        List<String> members=new ArrayList<>();
        JSONArray array=ride.optJSONArray("members");
        if(array==null){
            return members;
        }
        for(int i=0;i<array.length();i++){
            String value=array.optString(i,"");
            if(!value.isEmpty()){
                members.add(value);
            }
        }
        return members;
    }

    private static Ride toRide(JSONObject item) {
        Ride ride=new Ride();
        ride.remoteId=item.optString("objectId","");
        ride.fromPlace=item.optString("fromPlace","");
        ride.toPlace=item.optString("toPlace","");
        ride.departDate=item.optString("departDate","");
        ride.departTime=item.optString("departTime","");
        ride.seats=item.optInt("seats",1);
        ride.remoteMembers=readMembers(item);
        ride.memberCount=ride.remoteMembers.size();
        ride.status=item.optString("status",Ride.STATUS_OPEN);
        ride.ownerName=item.optString("owner","");
        ride.ownerAccount=item.optString("ownerAccount","");
        ride.note=item.optString("note","");
        ride.createdAt=item.optString("createdAt","");
        return ride;
    }

    /**
     * Tries the configured domain first, then the Bmob mirrors, and remembers the one that
     * answered so later requests go straight there. Mirrors are only used for Bmob domains,
     * so a self-hosted server is never silently replaced by the public cloud.
     */
    private static JSONObject request(String method,CloudConfig config,String path,JSONObject body,String forcedHost) throws IOException {
        String primary=forcedHost==null?normalize(config.getHost()):normalize(forcedHost);
        List<String> hosts=new ArrayList<>();
        hosts.add(primary);
        boolean bmob=primary.contains("bmobcloud.com")||primary.contains("codenow.cn")||primary.contains("bmobapp.com");
        if(bmob){
            for(String mirror:config.getHosts()){
                String value=normalize(mirror);
                if(!hosts.contains(value)){
                    hosts.add(value);
                }
            }
        }
        IOException last=null;
        for(String host:hosts){
            String base=normalize(host);
            try{
                JSONObject result=requestOnce(method,base,config,path,body);
                if(!base.equalsIgnoreCase(normalize(config.getHost()))){
                    config.setHost(base);
                }
                return result;
            }catch(HttpException e){
                throw e;
            }catch(IOException e){
                last=e;
            }
        }
        String reason=last==null?"unknown error":last.getMessage();
        throw new IOException("Cannot reach the cloud: "+reason);
    }

    private static JSONObject requestOnce(String method,String base,CloudConfig config,String path,JSONObject body) throws IOException {
        HttpURLConnection connection=null;
        try{
            URL url=new URL(base+path);
            connection=(HttpURLConnection)url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(TIMEOUT);
            connection.setReadTimeout(TIMEOUT);
            connection.setRequestProperty("Accept","application/json");
            connection.setRequestProperty("X-Bmob-Application-Id",config.getAppId());
            connection.setRequestProperty("X-Bmob-REST-API-Key",config.getRestKey());
            if(body!=null){
                byte[] data=body.toString().getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
                connection.setFixedLengthStreamingMode(data.length);
                OutputStream output=connection.getOutputStream();
                output.write(data);
                output.flush();
                output.close();
            }
            int code=connection.getResponseCode();
            InputStream stream=code>=200&&code<300?connection.getInputStream():connection.getErrorStream();
            String text=readAll(stream);
            if(code<200||code>=300){
                int bmobCode=0;
                String message="HTTP "+code;
                if(!text.isEmpty()){
                    try{
                        JSONObject error=new JSONObject(text);
                        bmobCode=error.optInt("code",0);
                        String detail=error.optString("error","");
                        if(!detail.isEmpty()){
                            message=detail;
                        }
                    }catch(Exception ignored){
                    }
                }
                throw new HttpException(code,bmobCode,friendly(code,bmobCode,message));
            }
            if(text.isEmpty()){
                return new JSONObject();
            }
            return new JSONObject(text);
        }catch(HttpException e){
            throw e;
        }catch(IOException e){
            throw e;
        }catch(Exception e){
            throw new IOException(e.getMessage()==null?"network error":e.getMessage());
        }finally{
            if(connection!=null){
                connection.disconnect();
            }
        }
    }

    private static String friendly(int httpCode,int bmobCode,String detail) {
        if(bmobCode==101||httpCode==401||httpCode==403){
            return "Cloud rejected the keys: "+detail;
        }
        if(bmobCode==102||httpCode==400){
            return "Cloud rejected the request: "+detail;
        }
        if(httpCode==404){
            return "Cloud table not found: "+detail;
        }
        if(httpCode>=500){
            return "Cloud server error ("+httpCode+"): "+detail;
        }
        return detail;
    }

    private static String normalize(String host) {
        String value=host==null?"":host.trim();
        if(value.isEmpty()){
            value=CloudConfig.DEFAULT_HOST;
        }
        if(!value.startsWith("http://")&&!value.startsWith("https://")){
            value="https://"+value;
        }
        while(value.endsWith("/")){
            value=value.substring(0,value.length()-1);
        }
        return value;
    }

    private static String readAll(InputStream stream) throws IOException {
        if(stream==null){
            return "";
        }
        ByteArrayOutputStream buffer=new ByteArrayOutputStream();
        byte[] chunk=new byte[2048];
        int read=stream.read(chunk);
        while(read!=-1){
            buffer.write(chunk,0,read);
            read=stream.read(chunk);
        }
        stream.close();
        return buffer.toString("UTF-8");
    }
}
