package com.example.shareride.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.shareride.model.Ride;
import com.example.shareride.model.TripMember;
import com.example.shareride.model.User;
import com.example.shareride.util.TimeUtil;
import com.example.shareride.util.Validator;

import java.util.ArrayList;
import java.util.List;

public class Repository {
    public static final int JOIN_OK=1;
    public static final int JOIN_NOT_FOUND=2;
    public static final int JOIN_OWNER=3;
    public static final int JOIN_ALREADY=4;
    public static final int JOIN_CLOSED=5;
    public static final int JOIN_FULL=6;

    public static final int LEAVE_OK=1;
    public static final int LEAVE_NOT_MEMBER=2;
    public static final int LEAVE_NOT_FOUND=3;

    private static Repository instance;
    private final DbHelper helper;

    private Repository(Context context) {
        helper=new DbHelper(context.getApplicationContext());
    }

    public static synchronized Repository get(Context context) {
        if(instance==null){
            instance=new Repository(context);
        }
        return instance;
    }

    private SQLiteDatabase writeDb() {
        return helper.getWritableDatabase();
    }

    private SQLiteDatabase readDb() {
        return helper.getReadableDatabase();
    }

    public User findUserByUsername(String username) {
        return queryUser("SELECT * FROM users WHERE username=?",new String[]{username});
    }

    public User findUserById(int userId) {
        return queryUser("SELECT * FROM users WHERE id=?",new String[]{String.valueOf(userId)});
    }

    public User findUserByStudentId(String studentId) {
        return queryUser("SELECT * FROM users WHERE student_id=?",new String[]{studentId});
    }

    private User queryUser(String sql,String[] args) {
        Cursor cursor=readDb().rawQuery(sql,args);
        User user=null;
        if(cursor.moveToFirst()){
            user=new User();
            user.id=cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            user.username=cursor.getString(cursor.getColumnIndexOrThrow("username"));
            user.password=cursor.getString(cursor.getColumnIndexOrThrow("password"));
            int saltIndex=cursor.getColumnIndex("salt");
            user.salt=saltIndex==-1?null:cursor.getString(saltIndex);
            user.name=cursor.getString(cursor.getColumnIndexOrThrow("name"));
            user.studentId=cursor.getString(cursor.getColumnIndexOrThrow("student_id"));
            user.phone=cursor.getString(cursor.getColumnIndexOrThrow("phone"));
            int remoteIndex=cursor.getColumnIndex("remote_id");
            user.remoteId=remoteIndex==-1?null:cursor.getString(remoteIndex);
        }
        cursor.close();
        return user;
    }

    public long insertUser(User user) {
        ContentValues values=new ContentValues();
        values.put("username",user.username);
        values.put("password",user.password);
        values.put("salt",user.salt);
        values.put("name",user.name);
        values.put("student_id",user.studentId);
        values.put("phone",user.phone);
        values.put("remote_id",user.remoteId);
        return writeDb().insert("users",null,values);
    }

    public void updateUserRemoteId(int userId,String remoteId) {
        if(userId<=0||Validator.isBlank(remoteId)){
            return;
        }
        ContentValues values=new ContentValues();
        values.put("remote_id",remoteId);
        writeDb().update("users",values,"id=?",singleArg(String.valueOf(userId)));
    }

    /**
     * Caches a cloud account on this phone. The cloud copy wins because it is the account the
     * student logs in with on every device.
     */
    public long cacheCloudUser(User user) {
        User existing=findUserByUsername(user.username);
        ContentValues values=new ContentValues();
        values.put("password",user.password);
        values.put("salt",user.salt);
        values.put("name",user.name);
        values.put("student_id",user.studentId);
        values.put("phone",user.phone);
        values.put("remote_id",user.remoteId);
        if(existing!=null){
            writeDb().update("users",values,"id=?",singleArg(String.valueOf(existing.id)));
            return existing.id;
        }
        values.put("username",user.username);
        return writeDb().insert("users",null,values);
    }

    public List<User> queryPendingUploadUsers() {
        List<User> users=new ArrayList<>();
        Cursor cursor=readDb().query("users",null,"remote_id IS NULL OR remote_id=''",null,null,null,"id ASC");
        while(cursor.moveToNext()){
            User user=new User();
            user.id=cursor.getInt(cursor.getColumnIndexOrThrow("id"));
            user.username=cursor.getString(cursor.getColumnIndexOrThrow("username"));
            user.password=cursor.getString(cursor.getColumnIndexOrThrow("password"));
            int saltIndex=cursor.getColumnIndex("salt");
            user.salt=saltIndex==-1?null:cursor.getString(saltIndex);
            user.name=cursor.getString(cursor.getColumnIndexOrThrow("name"));
            user.studentId=cursor.getString(cursor.getColumnIndexOrThrow("student_id"));
            user.phone=cursor.getString(cursor.getColumnIndexOrThrow("phone"));
            int remoteIndex=cursor.getColumnIndex("remote_id");
            user.remoteId=remoteIndex==-1?null:cursor.getString(remoteIndex);
            users.add(user);
        }
        cursor.close();
        return users;
    }

    public long insertRide(Ride ride) {
        ContentValues values=new ContentValues();
        values.put("owner_id",ride.ownerId);
        values.put("from_place",ride.fromPlace);
        values.put("to_place",ride.toPlace);
        values.put("depart_date",ride.departDate);
        values.put("depart_time",ride.departTime);
        values.put("seats",ride.seats);
        values.put("note",ride.note);
        values.put("status",Validator.isBlank(ride.status)?Ride.STATUS_OPEN:ride.status);
        values.put("created_at",ride.createdAt);
        values.put("remote_id",ride.remoteId);
        return writeDb().insert("rides",null,values);
    }

    public void updateRemoteId(long rideId,String remoteId) {
        if(rideId<=0||Validator.isBlank(remoteId)){
            return;
        }
        ContentValues values=new ContentValues();
        values.put("remote_id",remoteId);
        writeDb().update("rides",values,"id=?",singleArg(String.valueOf(rideId)));
    }

    public int deleteRideByRemoteId(String remoteId) {
        if(Validator.isBlank(remoteId)){
            return 0;
        }
        SQLiteDatabase db=writeDb();
        db.delete("trip_members","ride_id IN(SELECT id FROM rides WHERE remote_id=?)",singleArg(remoteId));
        return db.delete("rides","remote_id=?",singleArg(remoteId));
    }

    public Ride findRideById(int rideId) {
        return findRide(readDb(),rideId);
    }

    private Ride findRide(SQLiteDatabase db,int rideId) {
        Cursor cursor=db.rawQuery(RIDE_SELECT+" WHERE r.id=?",new String[]{String.valueOf(rideId)});
        Ride ride=null;
        if(cursor.moveToFirst()){
            ride=readRide(cursor);
        }
        cursor.close();
        return ride;
    }

    public List<Ride> queryAvailableRides(String fromPlace,String toPlace,String date) {
        StringBuilder sql=new StringBuilder(RIDE_SELECT+" WHERE r.status IN(?,?)");
        List<String> args=new ArrayList<>();
        args.add(Ride.STATUS_OPEN);
        args.add(Ride.STATUS_FULL);
        if(!Validator.isBlank(fromPlace)){
            sql.append(" AND r.from_place LIKE ?");
            args.add("%"+fromPlace.trim()+"%");
        }
        if(!Validator.isBlank(toPlace)){
            sql.append(" AND r.to_place LIKE ?");
            args.add("%"+toPlace.trim()+"%");
        }
        if(!Validator.isBlank(date)){
            sql.append(" AND r.depart_date=?");
            args.add(date.trim());
        }
        sql.append(" ORDER BY r.depart_date ASC,r.depart_time ASC,r.id DESC");
        return readRideList(sql.toString(),args.toArray(new String[0]));
    }

    public List<Ride> queryRidesByOwner(int ownerId) {
        return readRideList(RIDE_SELECT+" WHERE r.owner_id=? ORDER BY r.id DESC",singleArg(String.valueOf(ownerId)));
    }

    public List<Ride> queryMyRides(int userId) {
        String value=String.valueOf(userId);
        return readRideList(RIDE_SELECT+" WHERE r.owner_id=? OR EXISTS(SELECT 1 FROM trip_members m WHERE m.ride_id=r.id AND m.user_id=? AND m.member_status=?) ORDER BY r.depart_date DESC,r.id DESC",
                new String[]{value,value,TripMember.STATUS_JOINED});
    }

    /** Local rides that never reached the cloud, so they can be uploaded on the next sync. */
    public List<Ride> queryPendingUploadRides() {
        return readRideList(RIDE_SELECT+" WHERE (r.remote_id IS NULL OR r.remote_id='') AND r.status IN(?,?) ORDER BY r.id ASC",
                new String[]{Ride.STATUS_OPEN,Ride.STATUS_FULL});
    }

    public int joinRide(int rideId,int userId) {
        SQLiteDatabase db=writeDb();
        db.beginTransaction();
        try{
            Ride ride=findRide(db,rideId);
            if(ride==null){
                return JOIN_NOT_FOUND;
            }
            if(ride.ownerId==userId){
                return JOIN_OWNER;
            }
            if(isMember(db,rideId,userId)){
                return JOIN_ALREADY;
            }
            if(!Ride.STATUS_OPEN.equals(ride.status)){
                return JOIN_CLOSED;
            }
            int joined=countMembers(db,rideId);
            if(joined>=ride.seats){
                setRideStatus(db,rideId,Ride.STATUS_FULL);
                return JOIN_FULL;
            }
            ContentValues values=new ContentValues();
            values.put("ride_id",rideId);
            values.put("user_id",userId);
            values.put("joined_at",TimeUtil.now());
            values.put("member_status",TripMember.STATUS_JOINED);
            long rowId=db.insertWithOnConflict("trip_members",null,values,SQLiteDatabase.CONFLICT_IGNORE);
            if(rowId==-1){
                ContentValues update=new ContentValues();
                update.put("joined_at",values.getAsString("joined_at"));
                update.put("member_status",TripMember.STATUS_JOINED);
                db.update("trip_members",update,"ride_id=? AND user_id=?",new String[]{String.valueOf(rideId),String.valueOf(userId)});
            }
            if(joined+1>=ride.seats){
                setRideStatus(db,rideId,Ride.STATUS_FULL);
            }
            db.setTransactionSuccessful();
            return JOIN_OK;
        }finally{
            db.endTransaction();
        }
    }

    public int leaveRide(int rideId,int userId) {
        SQLiteDatabase db=writeDb();
        db.beginTransaction();
        try{
            Ride ride=findRide(db,rideId);
            if(ride==null){
                return LEAVE_NOT_FOUND;
            }
            if(!isMember(db,rideId,userId)){
                return LEAVE_NOT_MEMBER;
            }
            ContentValues values=new ContentValues();
            values.put("member_status",TripMember.STATUS_LEFT);
            db.update("trip_members",values,"ride_id=? AND user_id=? AND member_status=?",
                    new String[]{String.valueOf(rideId),String.valueOf(userId),TripMember.STATUS_JOINED});
            if(Ride.STATUS_FULL.equals(ride.status)){
                setRideStatus(db,rideId,Ride.STATUS_OPEN);
            }
            db.setTransactionSuccessful();
            return LEAVE_OK;
        }finally{
            db.endTransaction();
        }
    }

    public boolean cancelRide(int rideId,int userId) {
        return closeRide(rideId,userId,Ride.STATUS_CANCELLED);
    }

    public boolean completeRide(int rideId,int userId) {
        return closeRide(rideId,userId,Ride.STATUS_COMPLETED);
    }

    private boolean closeRide(int rideId,int userId,String target) {
        SQLiteDatabase db=writeDb();
        db.beginTransaction();
        try{
            Ride ride=findRide(db,rideId);
            if(ride==null||ride.ownerId!=userId){
                return false;
            }
            if(Ride.STATUS_CANCELLED.equals(ride.status)||Ride.STATUS_COMPLETED.equals(ride.status)){
                return false;
            }
            setRideStatus(db,rideId,target);
            db.setTransactionSuccessful();
            return true;
        }finally{
            db.endTransaction();
        }
    }

    public boolean isMember(int rideId,int userId) {
        return isMember(readDb(),rideId,userId);
    }

    private boolean isMember(SQLiteDatabase db,int rideId,int userId) {
        Cursor cursor=db.rawQuery("SELECT COUNT(*) FROM trip_members WHERE ride_id=? AND user_id=? AND member_status=?",
                new String[]{String.valueOf(rideId),String.valueOf(userId),TripMember.STATUS_JOINED});
        boolean member=false;
        if(cursor.moveToFirst()){
            member=cursor.getInt(0)>0;
        }
        cursor.close();
        return member;
    }

    public int countMembers(int rideId) {
        return countMembers(readDb(),rideId);
    }

    private int countMembers(SQLiteDatabase db,int rideId) {
        Cursor cursor=db.rawQuery("SELECT COUNT(*) FROM trip_members WHERE ride_id=? AND member_status=?",
                new String[]{String.valueOf(rideId),TripMember.STATUS_JOINED});
        int count=0;
        if(cursor.moveToFirst()){
            count=cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public List<TripMember> findMembers(int rideId) {
        Cursor cursor=readDb().rawQuery(MEMBER_SELECT+" WHERE m.ride_id=? AND m.member_status=? ORDER BY m.id ASC",
                new String[]{String.valueOf(rideId),TripMember.STATUS_JOINED});
        List<TripMember> list=new ArrayList<>();
        while(cursor.moveToNext()){
            list.add(readMember(cursor));
        }
        cursor.close();
        return list;
    }

    private void setRideStatus(SQLiteDatabase db,int rideId,String status) {
        ContentValues values=new ContentValues();
        values.put("status",status);
        db.update("rides",values,"id=?",singleArg(String.valueOf(rideId)));
    }

    private static final String RIDE_SELECT="SELECT r.id AS id,r.owner_id AS owner_id,r.from_place AS from_place,r.to_place AS to_place,r.depart_date AS depart_date,r.depart_time AS depart_time,r.seats AS seats,r.note AS note,r.status AS status,r.created_at AS created_at,r.remote_id AS remote_id,u.name AS owner_name,(SELECT COUNT(*) FROM trip_members m WHERE m.ride_id=r.id AND m.member_status='JOINED') AS member_count FROM rides r LEFT JOIN users u ON u.id=r.owner_id";

    private static final String MEMBER_SELECT="SELECT m.id AS id,m.ride_id AS ride_id,m.user_id AS user_id,m.joined_at AS joined_at,m.member_status AS member_status,u.name AS user_name,u.student_id AS student_id FROM trip_members m LEFT JOIN users u ON u.id=m.user_id";

    private List<Ride> readRideList(String sql,String[] args) {
        Cursor cursor=readDb().rawQuery(sql,args);
        List<Ride> list=new ArrayList<>();
        while(cursor.moveToNext()){
            list.add(readRide(cursor));
        }
        cursor.close();
        return list;
    }

    private Ride readRide(Cursor cursor) {
        Ride ride=new Ride();
        ride.id=cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        ride.ownerId=cursor.getInt(cursor.getColumnIndexOrThrow("owner_id"));
        ride.fromPlace=cursor.getString(cursor.getColumnIndexOrThrow("from_place"));
        ride.toPlace=cursor.getString(cursor.getColumnIndexOrThrow("to_place"));
        ride.departDate=cursor.getString(cursor.getColumnIndexOrThrow("depart_date"));
        ride.departTime=cursor.getString(cursor.getColumnIndexOrThrow("depart_time"));
        ride.seats=cursor.getInt(cursor.getColumnIndexOrThrow("seats"));
        ride.memberCount=cursor.getInt(cursor.getColumnIndexOrThrow("member_count"));
        ride.note=cursor.getString(cursor.getColumnIndexOrThrow("note"));
        ride.status=cursor.getString(cursor.getColumnIndexOrThrow("status"));
        ride.createdAt=cursor.getString(cursor.getColumnIndexOrThrow("created_at"));
        ride.ownerName=cursor.getString(cursor.getColumnIndexOrThrow("owner_name"));
        int remoteIndex=cursor.getColumnIndex("remote_id");
        ride.remoteId=remoteIndex==-1?null:cursor.getString(remoteIndex);
        return ride;
    }

    private TripMember readMember(Cursor cursor) {
        TripMember member=new TripMember();
        member.id=cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        member.rideId=cursor.getInt(cursor.getColumnIndexOrThrow("ride_id"));
        member.userId=cursor.getInt(cursor.getColumnIndexOrThrow("user_id"));
        member.joinedAt=cursor.getString(cursor.getColumnIndexOrThrow("joined_at"));
        member.status=cursor.getString(cursor.getColumnIndexOrThrow("member_status"));
        member.userName=cursor.getString(cursor.getColumnIndexOrThrow("user_name"));
        member.studentId=cursor.getString(cursor.getColumnIndexOrThrow("student_id"));
        return member;
    }

    private String[] singleArg(String value) {
        return new String[]{value};
    }
}
