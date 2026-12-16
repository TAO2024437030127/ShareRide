package com.example.shareride;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.example.shareride.util.CampusCatalog;
import com.example.shareride.util.Validator;

public class PickerTestActivity extends BaseActivity {
    private final ActivityResultLauncher<Intent> launcher=registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),new ActivityResultCallback<ActivityResult>() {
        @Override
        public void onActivityResult(ActivityResult result) {
            if(result.getResultCode()!=RESULT_OK||result.getData()==null){
                return;
            }
            String value=result.getData().getStringExtra(DestinationActivity.EXTRA_DESTINATION);
            if(Validator.isBlank(value)){
                return;
            }
            TextView resultText=findViewById(R.id.resultText);
            resultText.setText(getString(R.string.test_selected,value));
        }
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_picker_test);
        bindHeader(R.string.header_picker_test);
        showBackButton();
        TextView resultText=findViewById(R.id.resultText);
        resultText.setText(R.string.test_not_selected);
        Button openPicker=findViewById(R.id.openPicker);
        openPicker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                launcher.launch(new Intent(PickerTestActivity.this,DestinationActivity.class));
            }
        });
        buildDepartureList();
    }

    private void buildDepartureList() {
        LinearLayout container=findViewById(R.id.departureContainer);
        for(String campus:CampusCatalog.campuses()){
            TextView name=new TextView(this);
            name.setText(campus);
            name.setTextSize(14f);
            name.setTypeface(null,Typeface.BOLD);
            name.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
            container.addView(name,rowParams(container.getChildCount()==0?0:12));
            TextView gates=new TextView(this);
            gates.setText(TextUtils.join(", ",CampusCatalog.gates(campus)));
            gates.setTextSize(13f);
            gates.setTextColor(ContextCompat.getColor(this,R.color.text_secondary));
            container.addView(gates,rowParams(4));
        }
    }

    private LinearLayout.LayoutParams rowParams(int topMarginDp) {
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin=dp(topMarginDp);
        return params;
    }

    private int dp(int value) {
        return (int)(getResources().getDisplayMetrics().density*value);
    }
}
