package com.example.shareride.util;

import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.shareride.R;
import com.example.shareride.model.Ride;

public class TagHelper {
    public static void applyRideStatus(TextView tag,String status) {
        if(Ride.STATUS_FULL.equals(status)){
            style(tag,R.string.ride_status_full,R.color.warning,R.drawable.bg_tag_pending);
        }else if(Ride.STATUS_CANCELLED.equals(status)){
            style(tag,R.string.ride_status_cancelled,R.color.muted,R.drawable.bg_tag_cancelled);
        }else if(Ride.STATUS_COMPLETED.equals(status)){
            style(tag,R.string.ride_status_completed,R.color.primary,R.drawable.bg_tag_completed);
        }else{
            style(tag,R.string.ride_status_open,R.color.success,R.drawable.bg_tag_confirmed);
        }
    }

    private static void style(TextView tag,int textResId,int colorResId,int backgroundResId) {
        tag.setText(textResId);
        tag.setBackgroundResource(backgroundResId);
        tag.setTextColor(ContextCompat.getColor(tag.getContext(),colorResId));
    }
}
