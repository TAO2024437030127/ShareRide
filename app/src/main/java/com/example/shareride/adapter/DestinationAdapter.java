package com.example.shareride.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.R;
import com.example.shareride.util.StationCatalog;

import java.util.ArrayList;
import java.util.List;

public class DestinationAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_STATION=0;
    private static final int TYPE_CUSTOM=1;

    public interface OnDestinationClickListener {
        void onStationClick(StationCatalog.Station station);

        void onCustomClick();
    }

    private final List<StationCatalog.Station> data=new ArrayList<>();
    private final OnDestinationClickListener listener;

    public DestinationAdapter(OnDestinationClickListener listener) {
        this.listener=listener;
    }

    public void setData(List<StationCatalog.Station> stations) {
        data.clear();
        data.addAll(stations);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position==data.size()?TYPE_CUSTOM:TYPE_STATION;
    }

    @Override
    public int getItemCount() {
        return data.size()+1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent,int viewType) {
        LayoutInflater inflater=LayoutInflater.from(parent.getContext());
        if(viewType==TYPE_CUSTOM){
            return new CustomHolder(inflater.inflate(R.layout.item_custom_destination,parent,false));
        }
        return new StationHolder(inflater.inflate(R.layout.item_station,parent,false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder,int position) {
        if(holder instanceof StationHolder){
            ((StationHolder)holder).bind(data.get(position));
        }
    }

    class StationHolder extends RecyclerView.ViewHolder {
        final TextView nameText;
        final TextView detailText;

        StationHolder(@NonNull View itemView) {
            super(itemView);
            nameText=itemView.findViewById(R.id.stationName);
            detailText=itemView.findViewById(R.id.stationDetail);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    int position=getBindingAdapterPosition();
                    if(position==RecyclerView.NO_POSITION||position>=data.size()||listener==null){
                        return;
                    }
                    listener.onStationClick(data.get(position));
                }
            });
        }

        void bind(StationCatalog.Station station) {
            nameText.setText(station.name);
            detailText.setText(station.cn+" · "+station.type);
        }
    }

    class CustomHolder extends RecyclerView.ViewHolder {
        CustomHolder(@NonNull View itemView) {
            super(itemView);
            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    if(listener!=null){
                        listener.onCustomClick();
                    }
                }
            });
        }
    }
}
