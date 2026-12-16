package com.example.shareride.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.R;
import com.example.shareride.model.Ride;
import com.example.shareride.util.TagHelper;
import com.example.shareride.util.Validator;

import java.util.ArrayList;
import java.util.List;

public class RideAdapter extends RecyclerView.Adapter<RideAdapter.RideHolder> {
    public interface OnRideClickListener {
        void onRideClick(Ride ride);
    }

    public interface OnJoinClickListener {
        void onJoinClick(Ride ride);
    }

    public interface OnDeleteClickListener {
        void onDeleteClick(Ride ride);
    }

    private final List<Ride> data=new ArrayList<>();
    private final OnRideClickListener listener;
    private OnJoinClickListener joinListener;
    private OnDeleteClickListener deleteListener;
    private String currentUser="";

    public RideAdapter(OnRideClickListener listener) {
        this.listener=listener;
    }

    public void setData(List<Ride> rides) {
        data.clear();
        data.addAll(rides);
        notifyDataSetChanged();
    }

    public void enableJoin(OnJoinClickListener joinListener,OnDeleteClickListener deleteListener,String currentUser) {
        this.joinListener=joinListener;
        this.deleteListener=deleteListener;
        this.currentUser=currentUser==null?"":currentUser;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RideHolder onCreateViewHolder(@NonNull ViewGroup parent,int viewType) {
        View view=LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ride,parent,false);
        return new RideHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RideHolder holder,int position) {
        Context context=holder.itemView.getContext();
        final Ride ride=data.get(position);
        holder.routeText.setText(context.getString(R.string.ride_route,ride.fromPlace,ride.toPlace));
        holder.timeText.setText(context.getString(R.string.ride_time,ride.departDate,ride.departTime));
        holder.seatsText.setText(context.getString(R.string.ride_capacity,ride.memberCount,ride.seats));
        holder.ownerText.setText(context.getString(R.string.ride_owner,Validator.isBlank(ride.ownerName)?"":ride.ownerName));
        TagHelper.applyRideStatus(holder.rideTag,ride.status);
        holder.joinButton.setOnClickListener(null);
        boolean joined=ride.remoteMembers.contains(currentUser)&&!Validator.isBlank(currentUser);
        boolean mine=!Validator.isBlank(currentUser)&&(currentUser.equalsIgnoreCase(ride.ownerAccount)
                ||(Validator.isBlank(ride.ownerAccount)&&currentUser.equalsIgnoreCase(ride.ownerName)));
        boolean full=ride.memberCount>=ride.seats;
        if(joinListener==null||Validator.isBlank(ride.remoteId)){
            holder.actionRow.setVisibility(View.GONE);
            return;
        }
        holder.actionRow.setVisibility(View.VISIBLE);
        if(mine){
            holder.joinButton.setText(R.string.btn_delete);
            holder.joinButton.setEnabled(deleteListener!=null);
            holder.joinButton.setAlpha(deleteListener==null?0.5f:1f);
            holder.joinButton.setBackgroundResource(R.drawable.bg_button_outline);
            holder.joinButton.setTextColor(context.getColor(R.color.danger));
            if(deleteListener!=null){
                holder.joinButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        deleteListener.onDeleteClick(ride);
                    }
                });
            }
            return;
        }
        holder.joinButton.setBackgroundResource(R.drawable.bg_button_primary);
        holder.joinButton.setTextColor(context.getColor(R.color.white));
        if(joined){
            holder.joinButton.setText(R.string.btn_joined);
            holder.joinButton.setEnabled(false);
            holder.joinButton.setAlpha(0.5f);
        }else if(full){
            holder.joinButton.setText(R.string.btn_full);
            holder.joinButton.setEnabled(false);
            holder.joinButton.setAlpha(0.5f);
        }else{
            holder.joinButton.setText(R.string.btn_join_short);
            holder.joinButton.setEnabled(true);
            holder.joinButton.setAlpha(1f);
            holder.joinButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if(joinListener!=null){
                        joinListener.onJoinClick(ride);
                    }
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    class RideHolder extends RecyclerView.ViewHolder {
        final TextView routeText;
        final TextView timeText;
        final TextView seatsText;
        final TextView ownerText;
        final TextView rideTag;
        final View actionRow;
        final Button joinButton;

        RideHolder(@NonNull View itemView) {
            super(itemView);
            routeText=itemView.findViewById(R.id.rideRoute);
            timeText=itemView.findViewById(R.id.rideTime);
            seatsText=itemView.findViewById(R.id.rideSeats);
            ownerText=itemView.findViewById(R.id.rideOwner);
            rideTag=itemView.findViewById(R.id.rideTag);
            actionRow=itemView.findViewById(R.id.rideActionRow);
            joinButton=itemView.findViewById(R.id.rideJoinButton);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int position=getBindingAdapterPosition();
                    if(position==RecyclerView.NO_POSITION||listener==null){
                        return;
                    }
                    listener.onRideClick(data.get(position));
                }
            });
        }
    }
}
