package com.example.shareride;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.shareride.db.Repository;
import com.example.shareride.model.Ride;
import com.example.shareride.model.TripMember;
import com.example.shareride.model.User;
import com.example.shareride.util.TagHelper;
import com.example.shareride.util.Validator;

import java.util.List;

public class RideDetailActivity extends BaseActivity {
    public static final String EXTRA_RIDE_ID="ride_id";

    private int rideId;
    private Ride ride;
    private Button joinButton;
    private Button leaveButton;
    private Button completeButton;
    private Button cancelButton;
    private LinearLayout memberList;
    private TextView memberCountText;
    private TextView memberEmptyText;

    public static void start(Context context,int rideId) {
        Intent intent=new Intent(context,RideDetailActivity.class);
        intent.putExtra(EXTRA_RIDE_ID,rideId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_detail);
        bindHeader(R.string.header_ride_detail);
        showBackButton();
        rideId=getIntent().getIntExtra(EXTRA_RIDE_ID,0);
        joinButton=findViewById(R.id.joinButton);
        leaveButton=findViewById(R.id.leaveButton);
        completeButton=findViewById(R.id.completeButton);
        cancelButton=findViewById(R.id.cancelButton);
        memberList=findViewById(R.id.memberList);
        memberCountText=findViewById(R.id.memberCountText);
        memberEmptyText=findViewById(R.id.memberEmptyText);
        joinButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                joinRide();
            }
        });
        leaveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                leaveRide();
            }
        });
        completeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmClose(true);
            }
        });
        cancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                confirmClose(false);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        ride=repository.findRideById(rideId);
        if(ride==null){
            finish();
            return;
        }
        int userId=session.getUserId();
        boolean owner=ride.ownerId==userId;
        boolean member=repository.isMember(rideId,userId);
        boolean finished=Ride.STATUS_CANCELLED.equals(ride.status)||Ride.STATUS_COMPLETED.equals(ride.status);
        boolean open=Ride.STATUS_OPEN.equals(ride.status);
        TextView routeText=findViewById(R.id.routeText);
        TextView timeValue=findViewById(R.id.timeValue);
        TextView seatsValue=findViewById(R.id.seatsValue);
        TextView ownerValue=findViewById(R.id.ownerValue);
        TextView noteValue=findViewById(R.id.noteValue);
        routeText.setText(getString(R.string.ride_route,ride.fromPlace,ride.toPlace));
        TagHelper.applyRideStatus(findViewById(R.id.detailTag),ride.status);
        timeValue.setText(getString(R.string.ride_time,ride.departDate,ride.departTime));
        seatsValue.setText(getString(R.string.detail_capacity_value,ride.memberCount,ride.seats));
        ownerValue.setText(Validator.isBlank(ride.ownerName)?getString(R.string.profile_not_set):ride.ownerName);
        noteValue.setText(Validator.isBlank(ride.note)?getString(R.string.detail_note_empty):ride.note);
        bindMembers();
        joinButton.setVisibility(!owner&&!member&&!finished?View.VISIBLE:View.GONE);
        leaveButton.setVisibility(!owner&&member&&!finished?View.VISIBLE:View.GONE);
        completeButton.setVisibility(owner&&!finished?View.VISIBLE:View.GONE);
        cancelButton.setVisibility(owner&&!finished?View.VISIBLE:View.GONE);
        if(!owner&&!member&&!finished){
            joinButton.setEnabled(open);
            joinButton.setText(open?R.string.btn_join:R.string.btn_ride_full);
        }
    }

    private void bindMembers() {
        memberList.removeAllViews();
        memberCountText.setText(getString(R.string.member_count,ride.memberCount,ride.seats));
        User owner=repository.findUserById(ride.ownerId);
        String ownerName=Validator.isBlank(ride.ownerName)?getString(R.string.profile_not_set):ride.ownerName;
        String ownerStudentId=owner==null?"":owner.studentId;
        memberList.addView(createMemberRow(ownerName,ownerStudentId,true));
        List<TripMember> members=repository.findMembers(rideId);
        for(TripMember member:members){
            String name=Validator.isBlank(member.userName)?getString(R.string.profile_not_set):member.userName;
            memberList.addView(createMemberRow(name,member.studentId,false));
        }
        memberEmptyText.setVisibility(ride.memberCount==0?View.VISIBLE:View.GONE);
    }

    private View createMemberRow(String name,String studentId,boolean owner) {
        float density=getResources().getDisplayMetrics().density;
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0,(int)(density*5),0,(int)(density*5));
        TextView nameView=new TextView(this);
        nameView.setText(name);
        nameView.setTextSize(14);
        nameView.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
        row.addView(nameView,new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f));
        TextView idView=new TextView(this);
        idView.setText(Validator.maskStudentId(studentId));
        idView.setTextSize(12);
        idView.setTextColor(ContextCompat.getColor(this,R.color.text_hint));
        row.addView(idView,new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,LinearLayout.LayoutParams.WRAP_CONTENT));
        if(owner){
            TextView tag=new TextView(this);
            tag.setText(R.string.member_owner);
            tag.setTextSize(11);
            tag.setTextColor(ContextCompat.getColor(this,R.color.primary));
            tag.setBackgroundResource(R.drawable.bg_chip_active);
            tag.setPadding((int)(density*8),(int)(density*4),(int)(density*8),(int)(density*4));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMarginStart((int)(density*8));
            row.addView(tag,params);
        }
        return row;
    }

    private void joinRide() {
        if(!requireCurrentUser()){
            return;
        }
        int result=repository.joinRide(rideId,session.getUserId());
        if(result==Repository.JOIN_OK){
            toast(R.string.toast_join_ok);
        }else if(result==Repository.JOIN_FULL){
            toast(R.string.toast_join_full);
        }else if(result==Repository.JOIN_CLOSED){
            toast(R.string.toast_ride_closed);
        }else if(result==Repository.JOIN_ALREADY){
            toast(R.string.toast_join_duplicate);
        }else if(result==Repository.JOIN_OWNER){
            toast(R.string.toast_join_owner);
        }else{
            toast(R.string.toast_join_failed);
        }
        render();
    }

    private void leaveRide() {
        int result=repository.leaveRide(rideId,session.getUserId());
        if(result==Repository.LEAVE_OK){
            toast(R.string.toast_leave_ok);
        }else if(result==Repository.LEAVE_NOT_MEMBER){
            toast(R.string.toast_leave_not_member);
        }else{
            toast(R.string.toast_join_failed);
        }
        render();
    }

    private void confirmClose(final boolean complete) {
        new AlertDialog.Builder(this)
                .setTitle(complete?R.string.dialog_complete_ride_title:R.string.dialog_cancel_ride_title)
                .setMessage(complete?R.string.dialog_complete_ride_msg:R.string.dialog_cancel_ride_msg)
                .setPositiveButton(R.string.btn_confirm,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        boolean ok=complete?repository.completeRide(rideId,session.getUserId()):repository.cancelRide(rideId,session.getUserId());
                        if(ok){
                            toast(complete?R.string.toast_ride_completed:R.string.toast_ride_cancelled);
                        }else{
                            toast(R.string.toast_join_failed);
                        }
                        render();
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }
}
