package com.example.shareride.model;

public class TripMember {
    public static final String STATUS_JOINED="JOINED";
    public static final String STATUS_LEFT="LEFT";

    public int id;
    public int rideId;
    public int userId;
    public String userName;
    public String studentId;
    public String joinedAt;
    public String status;
}
