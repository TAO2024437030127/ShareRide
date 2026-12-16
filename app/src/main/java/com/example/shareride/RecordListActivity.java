package com.example.shareride;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.adapter.RideAdapter;
import com.example.shareride.model.Ride;

import java.util.ArrayList;
import java.util.List;

public class RecordListActivity extends BaseActivity {
    private RideAdapter adapter;
    private View emptyView;
    private TextView emptyText;
    private TextView[] chips;
    private String currentFilter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_record_list);
        bindHeader(R.string.header_trip_list);
        setupBottomNav(R.id.navRecord);
        emptyView=findViewById(R.id.emptyView);
        emptyText=findViewById(R.id.emptyText);
        chips=new TextView[]{findViewById(R.id.chipAll),findViewById(R.id.chipOpen),findViewById(R.id.chipFull),findViewById(R.id.chipCompleted),findViewById(R.id.chipCancelled)};
        adapter=new RideAdapter(new RideAdapter.OnRideClickListener() {
            @Override
            public void onRideClick(Ride ride) {
                RideDetailActivity.start(RecordListActivity.this,ride.id);
            }
        });
        RecyclerView list=findViewById(R.id.recordList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        for(int i=0;i<chips.length;i++){
            final int index=i;
            chips[i].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    selectFilter(index);
                }
            });
        }
        selectFilter(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void selectFilter(int index) {
        String[] filters={null,Ride.STATUS_OPEN,Ride.STATUS_FULL,Ride.STATUS_COMPLETED,Ride.STATUS_CANCELLED};
        currentFilter=filters[index];
        for(int i=0;i<chips.length;i++){
            boolean active=i==index;
            chips[i].setBackgroundResource(active?R.drawable.bg_chip_active:R.drawable.bg_chip_normal);
            chips[i].setTextColor(ContextCompat.getColor(this,active?R.color.primary:R.color.text_secondary));
        }
        emptyText.setText(currentFilter==null?R.string.empty_trip:R.string.empty_trip_filter);
        reload();
    }

    private void reload() {
        List<Ride> all=repository.queryMyRides(session.getUserId());
        List<Ride> filtered=new ArrayList<>();
        for(Ride ride:all){
            if(currentFilter==null||currentFilter.equals(ride.status)){
                filtered.add(ride);
            }
        }
        adapter.setData(filtered);
        emptyView.setVisibility(filtered.isEmpty()?View.VISIBLE:View.GONE);
    }
}
