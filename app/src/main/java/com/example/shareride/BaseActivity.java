package com.example.shareride;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.shareride.db.Repository;
import com.example.shareride.model.User;
import com.example.shareride.util.Session;

public class BaseActivity extends AppCompatActivity {
    protected Session session;
    protected Repository repository;
    protected User currentUser;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session=new Session(this);
        repository=Repository.get(this);
    }

    protected void loadCurrentUser() {
        currentUser=repository.findUserById(session.getUserId());
    }

    protected boolean requireCurrentUser() {
        try{
            loadCurrentUser();
        }catch(Exception e){
            currentUser=null;
        }
        if(currentUser!=null){
            return true;
        }
        session.clear();
        restartToLogin();
        return false;
    }

    protected void bindHeader(int titleResId) {
        TextView title=findViewById(R.id.headerTitle);
        if(title!=null){
            title.setText(titleResId);
        }
        ImageView back=findViewById(R.id.headerBack);
        if(back!=null){
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    finish();
                }
            });
        }
    }

    protected void showBackButton() {
        ImageView back=findViewById(R.id.headerBack);
        if(back!=null){
            back.setVisibility(View.VISIBLE);
        }
    }

    protected void setHeaderSubtitle(int subtitleResId) {
        TextView subtitle=findViewById(R.id.headerSubtitle);
        if(subtitle!=null){
            subtitle.setVisibility(View.VISIBLE);
            subtitle.setText(subtitleResId);
        }
    }

    protected void setupBottomNav(int activeItemId) {
        bindNavItem(R.id.navHome,R.id.navHomeIcon,R.id.navHomeText,HomeActivity.class,activeItemId);
        bindNavItem(R.id.navRide,R.id.navRideIcon,R.id.navRideText,RideListActivity.class,activeItemId);
        bindNavItem(R.id.navPublish,R.id.navPublishIcon,R.id.navPublishText,PublishRideActivity.class,activeItemId);
        bindNavItem(R.id.navRecord,R.id.navRecordIcon,R.id.navRecordText,RecordListActivity.class,activeItemId);
        bindNavItem(R.id.navProfile,R.id.navProfileIcon,R.id.navProfileText,ProfileActivity.class,activeItemId);
    }

    protected void hideBottomNav() {
        View nav=findViewById(R.id.bottomNav);
        if(nav!=null){
            nav.setVisibility(View.GONE);
        }
    }

    private void bindNavItem(int itemId,int iconId,int textId,final Class<?> target,int activeItemId) {
        View item=findViewById(itemId);
        ImageView icon=findViewById(iconId);
        TextView text=findViewById(textId);
        if(item==null||icon==null||text==null){
            return;
        }
        boolean active=itemId==activeItemId;
        int color=ContextCompat.getColor(this,active?R.color.primary:R.color.nav_inactive);
        icon.setColorFilter(color);
        text.setTextColor(color);
        text.setTypeface(null,active?Typeface.BOLD:Typeface.NORMAL);
        if(active){
            return;
        }
        item.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent=new Intent(BaseActivity.this,target);
                intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                startActivity(intent);
            }
        });
    }

    protected void goTo(Class<?> target) {
        startActivity(new Intent(this,target));
    }

    protected void restartTo(Class<?> target) {
        Intent intent=new Intent(this,target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected void restartToLogin() {
        restartTo(LoginActivity.class);
    }

    protected void toast(int resId) {
        Toast.makeText(this,resId,Toast.LENGTH_SHORT).show();
    }

    protected void toast(String text) {
        Toast.makeText(this,text,Toast.LENGTH_SHORT).show();
    }
}
