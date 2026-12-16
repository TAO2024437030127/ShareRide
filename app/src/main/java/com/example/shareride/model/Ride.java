package com.example.shareride.model;

public class Ride {
    public static final String STATUS_OPEN="OPEN";
    public static final String STATUS_FULL="FULL";
    public static final String STATUS_CANCELLED="CANCELLED";
    public static final String STATUS_COMPLETED="COMPLETED";

    public int id;
    public int ownerId;
    public String ownerName;
    public String fromPlace;
    public String toPlace;
    public String departDate;
    public String departTime;
    public int seats;
    public int memberCount;
    public String note;
    public String status;
    public String createdAt;
    public String remoteId;
    public String ownerAccount;
    public java.util.List<String> remoteMembers=new java.util.ArrayList<>();

    public int seatsLeft() {
        return Math.max(0,seats-memberCount);
    }
}
