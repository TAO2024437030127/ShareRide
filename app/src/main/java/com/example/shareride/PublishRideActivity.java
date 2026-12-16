package com.example.shareride;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.shareride.model.Ride;
import com.example.shareride.model.User;
import com.example.shareride.net.CloudApi;
import com.example.shareride.net.CloudConfig;
import com.example.shareride.util.CampusCatalog;
import com.example.shareride.util.FormConfig;
import com.example.shareride.util.TimeUtil;
import com.example.shareride.util.Validator;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class PublishRideActivity extends BaseActivity {
    private final ActivityResultLauncher<Intent> destinationLauncher=registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),new ActivityResultCallback<ActivityResult>() {
        @Override
        public void onActivityResult(ActivityResult result) {
            if(result.getResultCode()!=RESULT_OK||result.getData()==null){
                return;
            }
            String value=result.getData().getStringExtra(DestinationActivity.EXTRA_DESTINATION);
            if(Validator.isBlank(value)){
                return;
            }
            destination=value;
            showDestination();
        }
    });

    private RadioGroup campusGroup;
    private RadioGroup gateGroup;
    private TextView destinationValue;
    private TextView dateValue;
    private TextView timeValue;
    private Spinner seatsSpinner;
    private EditText noteInput;
    private String destination;
    private String departDate;
    private String departTime;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publish_ride);
        bindHeader(R.string.header_publish);
        setupBottomNav(R.id.navPublish);
        campusGroup=findViewById(R.id.campusGroup);
        gateGroup=findViewById(R.id.gateGroup);
        destinationValue=findViewById(R.id.destinationValue);
        dateValue=findViewById(R.id.dateValue);
        timeValue=findViewById(R.id.timeValue);
        seatsSpinner=findViewById(R.id.seatsSpinner);
        noteInput=findViewById(R.id.noteInput);
        Button publishButton=findViewById(R.id.publishButton);
        View destinationField=findViewById(R.id.destinationField);
        View dateField=findViewById(R.id.dateField);
        View timeField=findViewById(R.id.timeField);
        publishButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                checkAndPublish();
            }
        });
        destinationField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                destinationLauncher.launch(new Intent(PublishRideActivity.this,DestinationActivity.class));
            }
        });
        dateField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showDatePicker();
            }
        });
        timeField.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showTimePicker();
            }
        });
        buildSeatOptions();
        buildCampusGroup();
        showDestination();
        showDepartDate();
        showDepartTime();
    }

    private void buildSeatOptions() {
        List<String> options=new ArrayList<>();
        for(int seats=FormConfig.SEAT_MIN;seats<=FormConfig.SEAT_MAX;seats++){
            options.add(String.valueOf(seats));
        }
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,R.layout.item_spinner_selected,options);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        seatsSpinner.setAdapter(adapter);
    }

    private void buildCampusGroup() {
        campusGroup.removeAllViews();
        final List<String> campuses=CampusCatalog.campuses();
        for(int i=0;i<campuses.size();i++){
            RadioButton button=createOption(campuses.get(i));
            campusGroup.addView(button);
            if(i==0){
                button.setChecked(true);
            }
        }
        campusGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group,int checkedId) {
                buildGateGroup(selectedText(group));
            }
        });
        buildGateGroup(campuses.get(0));
    }

    private void buildGateGroup(String campus) {
        gateGroup.removeAllViews();
        for(String gate:CampusCatalog.gates(campus)){
            gateGroup.addView(createOption(gate));
        }
    }

    private RadioButton createOption(String text) {
        RadioButton button=new RadioButton(this);
        button.setId(View.generateViewId());
        button.setText(text);
        button.setTextSize(15f);
        button.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
        button.setButtonTintList(ColorStateList.valueOf(ContextCompat.getColor(this,R.color.primary)));
        return button;
    }

    private String selectedText(RadioGroup group) {
        int checkedId=group.getCheckedRadioButtonId();
        if(checkedId==-1){
            return "";
        }
        View checked=group.findViewById(checkedId);
        if(checked instanceof RadioButton){
            return ((RadioButton)checked).getText().toString();
        }
        return "";
    }

    private int selectedSeats() {
        Object item=seatsSpinner.getSelectedItem();
        if(item==null){
            return 0;
        }
        return Validator.toInt(item.toString(),0);
    }

    private void showDatePicker() {
        Calendar calendar=Calendar.getInstance();
        Date selected=TimeUtil.parseDate(departDate);
        if(selected!=null){
            calendar.setTime(selected);
        }
        DatePickerDialog dialog=new DatePickerDialog(this,new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view,int year,int month,int dayOfMonth) {
                Calendar picked=Calendar.getInstance();
                picked.set(year,month,dayOfMonth);
                departDate=TimeUtil.formatDate(picked.getTime());
                showDepartDate();
                checkTimeAgainstDate();
            }
        },calendar.get(Calendar.YEAR),calendar.get(Calendar.MONTH),calendar.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(TimeUtil.earliestDateMillis(FormConfig.MIN_DAYS_AHEAD));
        dialog.show();
    }

    private void showTimePicker() {
        if(Validator.isBlank(departDate)){
            toast(R.string.toast_time_need_date);
            return;
        }
        final boolean today=isToday(departDate);
        Calendar now=Calendar.getInstance();
        int hour=now.get(Calendar.HOUR_OF_DAY);
        int minute=now.get(Calendar.MINUTE);
        int[] stored=parseTimeOf(departTime);
        if(stored!=null){
            hour=stored[0];
            minute=stored[1];
        }
        if(today&&!isTimeStillValid(hour,minute)){
            hour=now.get(Calendar.HOUR_OF_DAY);
            minute=now.get(Calendar.MINUTE);
        }
        View content=LayoutInflater.from(this).inflate(R.layout.dialog_time_picker,null);
        final TimePicker picker=content.findViewById(R.id.timePicker);
        TextView timeHint=content.findViewById(R.id.timeHint);
        picker.setIs24HourView(true);
        picker.setHour(hour);
        picker.setMinute(minute);
        if(today){
            timeHint.setVisibility(View.VISIBLE);
            timeHint.setText(getString(R.string.time_earliest_hint,TimeUtil.formatTime(now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE))));
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_time_title)
                .setView(content)
                .setPositiveButton(R.string.btn_confirm,new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog,int which) {
                        int pickedHour=picker.getHour();
                        int pickedMinute=picker.getMinute();
                        if(today&&!isTimeStillValid(pickedHour,pickedMinute)){
                            toast(R.string.toast_time_passed);
                            return;
                        }
                        departTime=TimeUtil.formatTime(pickedHour,pickedMinute);
                        showDepartTime();
                    }
                })
                .setNegativeButton(R.string.btn_cancel,null)
                .show();
    }

    private boolean isToday(String date) {
        return date!=null&&date.equals(TimeUtil.formatDate(new Date()));
    }

    private boolean isTimeStillValid(int hour,int minute) {
        Calendar now=Calendar.getInstance();
        return hour*60+minute>=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
    }

    private boolean isTimeStillValid(String time) {
        int[] parts=parseTimeOf(time);
        if(parts==null){
            return false;
        }
        return isTimeStillValid(parts[0],parts[1]);
    }

    private int[] parseTimeOf(String text) {
        if(Validator.isBlank(text)){
            return null;
        }
        String[] parts=text.split(":");
        if(parts.length!=2){
            return null;
        }
        int hour=Validator.toInt(parts[0],-1);
        int minute=Validator.toInt(parts[1],-1);
        if(hour<0||minute<0){
            return null;
        }
        return new int[]{hour,minute};
    }

    private void checkTimeAgainstDate() {
        if(Validator.isBlank(departTime)){
            return;
        }
        if(isToday(departDate)&&!isTimeStillValid(departTime)){
            departTime=null;
            showDepartTime();
            toast(R.string.toast_time_passed);
        }
    }

    private void showDepartDate() {
        if(Validator.isBlank(departDate)){
            dateValue.setText(R.string.hint_select_date);
            dateValue.setTextColor(ContextCompat.getColor(this,R.color.text_hint));
            return;
        }
        dateValue.setText(departDate);
        dateValue.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
    }

    private void showDepartTime() {
        if(Validator.isBlank(departTime)){
            timeValue.setText(R.string.hint_select_time);
            timeValue.setTextColor(ContextCompat.getColor(this,R.color.text_hint));
            return;
        }
        timeValue.setText(departTime);
        timeValue.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
    }

    private void showDestination() {
        if(Validator.isBlank(destination)){
            destinationValue.setText(R.string.hint_select_destination);
            destinationValue.setTextColor(ContextCompat.getColor(this,R.color.text_hint));
            return;
        }
        destinationValue.setText(destination);
        destinationValue.setTextColor(ContextCompat.getColor(this,R.color.text_primary));
    }

    private void checkAndPublish() {
        String campus=selectedText(campusGroup);
        String gate=selectedText(gateGroup);
        if(Validator.isBlank(gate)){
            toast(R.string.toast_gate_empty);
            return;
        }
        if(Validator.isBlank(destination)){
            toast(R.string.toast_destination_empty);
            return;
        }
        if(Validator.isBlank(departDate)){
            toast(R.string.toast_date_empty);
            return;
        }
        if(Validator.isBlank(departTime)){
            toast(R.string.toast_time_empty);
            return;
        }
        if(isToday(departDate)&&!isTimeStillValid(departTime)){
            toast(R.string.toast_time_passed);
            return;
        }
        int seats=selectedSeats();
        if(seats<FormConfig.SEAT_MIN||seats>FormConfig.SEAT_MAX){
            toast(R.string.toast_seats_invalid);
            return;
        }
        Ride ride=new Ride();
        ride.ownerId=session.getUserId();
        ride.fromPlace=CampusCatalog.buildFromPlace(campus,gate);
        ride.toPlace=destination;
        ride.departDate=departDate;
        ride.departTime=departTime;
        ride.seats=seats;
        ride.note=noteInput.getText().toString().trim();
        ride.status=Ride.STATUS_OPEN;
        ride.createdAt=TimeUtil.now();
        User owner=repository.findUserById(session.getUserId());
        ride.ownerName=owner==null?"":owner.name;
        ride.ownerAccount=owner==null?"":owner.username;
        long localId=repository.insertRide(ride);
        pushToCloud(localId,ride);
        toast(R.string.toast_publish_ok);
        clearForm();
        Intent intent=new Intent(this,RideListActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
        finish();
    }

    private void pushToCloud(final long localId,final Ride source) {
        if(Validator.isBlank(source.fromPlace)||Validator.isBlank(source.toPlace)){
            return;
        }
        final CloudConfig config=new CloudConfig(this);
        if(!config.isConfigured()){
            return;
        }
        final android.content.Context appContext=getApplicationContext();
        CloudApi.runAsync(new Runnable() {
            @Override
            public void run() {
                try{
                    String remoteId=CloudApi.createRide(config,source);
                    repository.updateRemoteId(localId,remoteId);
                }catch(final Exception e){
                    final String reason=e.getMessage()==null?"":e.getMessage();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(appContext,getString(R.string.toast_publish_local_only)+"\n"+reason,Toast.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }

    private void clearForm() {
        noteInput.setText("");
        seatsSpinner.setSelection(0);
        destination=null;
        departDate=null;
        departTime=null;
        showDestination();
        showDepartDate();
        showDepartTime();
        campusGroup.check(campusGroup.getChildAt(0).getId());
        buildGateGroup(selectedText(campusGroup));
    }
}
