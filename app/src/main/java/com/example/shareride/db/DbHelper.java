package com.example.shareride.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.shareride.util.PasswordUtil;

import java.util.ArrayList;
import java.util.List;

public class DbHelper extends SQLiteOpenHelper {
    public static final String DB_NAME="shareride.db";
    public static final int DB_VERSION=5;

    private static final String CREATE_USERS="CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY AUTOINCREMENT,username TEXT NOT NULL UNIQUE,password TEXT NOT NULL,salt TEXT,name TEXT,student_id TEXT,phone TEXT,remote_id TEXT)";
    private static final String CREATE_RIDES="CREATE TABLE IF NOT EXISTS rides(id INTEGER PRIMARY KEY AUTOINCREMENT,owner_id INTEGER NOT NULL,from_place TEXT NOT NULL,to_place TEXT NOT NULL,depart_date TEXT NOT NULL,depart_time TEXT NOT NULL,seats INTEGER NOT NULL,note TEXT,status TEXT NOT NULL,created_at TEXT NOT NULL,remote_id TEXT)";
    private static final String CREATE_MEMBERS="CREATE TABLE IF NOT EXISTS trip_members(id INTEGER PRIMARY KEY AUTOINCREMENT,ride_id INTEGER NOT NULL,user_id INTEGER NOT NULL,joined_at TEXT NOT NULL,member_status TEXT NOT NULL,UNIQUE(ride_id,user_id))";

    private final Context context;

    public DbHelper(Context context) {
        super(context,DB_NAME,null,DB_VERSION);
        this.context=context.getApplicationContext();
    }

    @Override
    public SQLiteDatabase getWritableDatabase() {
        return openWithRecovery(true);
    }

    @Override
    public SQLiteDatabase getReadableDatabase() {
        return openWithRecovery(false);
    }

    private SQLiteDatabase openWithRecovery(boolean writable) {
        try{
            return writable?super.getWritableDatabase():super.getReadableDatabase();
        }catch(SQLiteException e){
            resetDatabase();
            return writable?super.getWritableDatabase():super.getReadableDatabase();
        }
    }

    private void resetDatabase() {
        try{
            close();
        }catch(Exception ignored){
        }
        context.deleteDatabase(DB_NAME);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USERS);
        db.execSQL(CREATE_RIDES);
        db.execSQL(CREATE_MEMBERS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        try{
            if(oldVersion<3){
                upgradeToV3(db);
            }
            if(oldVersion<4){
                ensureRideRemoteColumn(db);
            }
            if(oldVersion<5){
                ensureUserRemoteColumn(db);
            }
        }catch(SQLiteException e){
            rebuild(db);
        }
    }

    @Override
    public void onDowngrade(SQLiteDatabase db,int oldVersion,int newVersion) {
        rebuild(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        try{
            ensureSchema(db);
        }catch(SQLiteException ignored){
        }
    }

    private void rebuild(SQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS trip_members");
        db.execSQL("DROP TABLE IF EXISTS requests");
        db.execSQL("DROP TABLE IF EXISTS records");
        db.execSQL("DROP TABLE IF EXISTS rides");
        db.execSQL("DROP TABLE IF EXISTS users");
        onCreate(db);
    }

    private void ensureSchema(SQLiteDatabase db) {
        db.execSQL(CREATE_USERS);
        db.execSQL(CREATE_RIDES);
        db.execSQL(CREATE_MEMBERS);
        if(!hasColumn(db,"users","salt")){
            db.execSQL("ALTER TABLE users ADD COLUMN salt TEXT");
        }
        ensureRideRemoteColumn(db);
        ensureUserRemoteColumn(db);
        hashPasswords(db);
    }

    private void ensureUserRemoteColumn(SQLiteDatabase db) {
        if(tableExists(db,"users")&&!hasColumn(db,"users","remote_id")){
            db.execSQL("ALTER TABLE users ADD COLUMN remote_id TEXT");
        }
    }

    private void ensureRideRemoteColumn(SQLiteDatabase db) {
        if(tableExists(db,"rides")&&!hasColumn(db,"rides","remote_id")){
            db.execSQL("ALTER TABLE rides ADD COLUMN remote_id TEXT");
        }
    }

    private void upgradeToV3(SQLiteDatabase db) {
        db.execSQL(CREATE_MEMBERS);
        if(tableExists(db,"users")&&!hasColumn(db,"users","salt")){
            db.execSQL("ALTER TABLE users ADD COLUMN salt TEXT");
        }
        hashPasswords(db);
        if(tableExists(db,"requests")){
            db.execSQL("INSERT OR IGNORE INTO trip_members(ride_id,user_id,joined_at,member_status) SELECT ride_id,from_user_id,created_at,'JOINED' FROM requests WHERE status='ACCEPTED'");
        }
        if(tableExists(db,"records")){
            db.execSQL("INSERT OR IGNORE INTO trip_members(ride_id,user_id,joined_at,member_status) SELECT r.ride_id,r.user_b_id,r.updated_at,'JOINED' FROM records r JOIN rides p ON p.id=r.ride_id WHERE r.user_b_id<>p.owner_id AND r.status<>'CANCELLED'");
            db.execSQL("INSERT OR IGNORE INTO trip_members(ride_id,user_id,joined_at,member_status) SELECT r.ride_id,r.user_a_id,r.updated_at,'JOINED' FROM records r JOIN rides p ON p.id=r.ride_id WHERE r.user_a_id<>p.owner_id AND r.status<>'CANCELLED'");
        }
        if(tableExists(db,"rides")){
            db.execSQL("UPDATE rides SET status='COMPLETED' WHERE status='CLOSED'");
            db.execSQL("UPDATE rides SET status='OPEN' WHERE status='MATCHED'");
            db.execSQL("UPDATE rides SET status='FULL' WHERE status='OPEN' AND (SELECT COUNT(*) FROM trip_members m WHERE m.ride_id=rides.id AND m.member_status='JOINED')>=seats");
        }
        db.execSQL("DROP TABLE IF EXISTS requests");
        db.execSQL("DROP TABLE IF EXISTS records");
    }

    private void hashPasswords(SQLiteDatabase db) {
        if(!tableExists(db,"users")||!hasColumn(db,"users","salt")){
            return;
        }
        Cursor cursor=db.rawQuery("SELECT id,password FROM users WHERE salt IS NULL OR salt=''",null);
        List<Integer> ids=new ArrayList<>();
        List<String> passwords=new ArrayList<>();
        while(cursor.moveToNext()){
            ids.add(cursor.getInt(0));
            passwords.add(cursor.getString(1));
        }
        cursor.close();
        for(int i=0;i<ids.size();i++){
            String salt=PasswordUtil.newSalt();
            ContentValues values=new ContentValues();
            values.put("salt",salt);
            values.put("password",PasswordUtil.hash(passwords.get(i),salt));
            db.update("users",values,"id=?",new String[]{String.valueOf(ids.get(i))});
        }
    }

    private boolean tableExists(SQLiteDatabase db,String table) {
        Cursor cursor=db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?",new String[]{table});
        boolean exists=cursor.moveToFirst();
        cursor.close();
        return exists;
    }

    private boolean hasColumn(SQLiteDatabase db,String table,String column) {
        Cursor cursor=db.rawQuery("PRAGMA table_info("+table+")",null);
        boolean found=false;
        while(cursor.moveToNext()){
            String name=cursor.getString(cursor.getColumnIndexOrThrow("name"));
            if(column.equals(name)){
                found=true;
                break;
            }
        }
        cursor.close();
        return found;
    }
}
