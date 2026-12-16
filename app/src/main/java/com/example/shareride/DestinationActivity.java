package com.example.shareride;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.shareride.adapter.DestinationAdapter;
import com.example.shareride.util.StationCatalog;
import com.example.shareride.util.Validator;

import java.util.List;

public class DestinationActivity extends BaseActivity {
    public static final String EXTRA_DESTINATION="destination";

    private EditText searchInput;
    private EditText customInput;
    private View listArea;
    private View customPanel;
    private TextView countText;
    private TextView emptyHint;
    private DestinationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_destination);
        bindHeader(R.string.header_destination);
        showBackButton();
        listArea=findViewById(R.id.listArea);
        customPanel=findViewById(R.id.customPanel);
        searchInput=findViewById(R.id.searchInput);
        customInput=findViewById(R.id.customInput);
        countText=findViewById(R.id.countText);
        emptyHint=findViewById(R.id.emptyHint);
        Button customConfirm=findViewById(R.id.customConfirm);
        Button backToStations=findViewById(R.id.backToStations);
        adapter=new DestinationAdapter(new DestinationAdapter.OnDestinationClickListener() {
            @Override
            public void onStationClick(StationCatalog.Station station) {
                deliver(station.name);
            }

            @Override
            public void onCustomClick() {
                showCustomPanel();
            }
        });
        RecyclerView stationList=findViewById(R.id.stationList);
        stationList.setLayoutManager(new LinearLayoutManager(this));
        stationList.setAdapter(adapter);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text,int start,int count,int after) {
            }

            @Override
            public void onTextChanged(CharSequence text,int start,int before,int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                applySearch();
            }
        });
        customConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                submitCustom();
            }
        });
        backToStations.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showStationList();
            }
        });
        View back=findViewById(R.id.headerBack);
        if(back!=null){
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    handleBack();
                }
            });
        }
        getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if(customPanel.getVisibility()==View.VISIBLE){
                    showStationList();
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
        applySearch();
    }

    private void applySearch() {
        List<StationCatalog.Station> result=StationCatalog.search(searchInput.getText().toString());
        adapter.setData(result);
        countText.setText(getString(R.string.stations_count,result.size()));
        emptyHint.setVisibility(result.isEmpty()?View.VISIBLE:View.GONE);
    }

    private void handleBack() {
        if(customPanel.getVisibility()==View.VISIBLE){
            showStationList();
            return;
        }
        finish();
    }

    private void showCustomPanel() {
        listArea.setVisibility(View.GONE);
        customPanel.setVisibility(View.VISIBLE);
        customInput.setText("");
        customInput.requestFocus();
        showKeyboard();
    }

    private void showStationList() {
        customInput.setText("");
        customInput.clearFocus();
        hideKeyboard();
        customPanel.setVisibility(View.GONE);
        listArea.setVisibility(View.VISIBLE);
    }

    private void submitCustom() {
        String value=customInput.getText().toString().trim();
        if(Validator.isBlank(value)){
            toast(R.string.toast_custom_empty);
            return;
        }
        deliver(value);
    }

    private void deliver(String value) {
        hideKeyboard();
        Intent intent=new Intent();
        intent.putExtra(EXTRA_DESTINATION,value);
        setResult(RESULT_OK,intent);
        finish();
    }

    private void showKeyboard() {
        InputMethodManager manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(manager!=null){
            manager.showSoftInput(customInput,InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void hideKeyboard() {
        InputMethodManager manager=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE);
        if(manager!=null){
            manager.hideSoftInputFromWindow(customInput.getWindowToken(),0);
        }
    }
}
