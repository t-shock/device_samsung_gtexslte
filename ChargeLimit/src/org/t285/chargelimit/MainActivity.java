package org.t285.chargelimit;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.service.quicksettings.TileService;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private Switch mEnable;
    private SeekBar mLimit;
    private TextView mLimitLabel, mResumeLabel, mStatus;
    private final Handler mHandler = new Handler();
    private Intent mBattery;

    private final BroadcastReceiver mBatteryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { mBattery = i; updateStatus(); }
    };
    // kernel applies the property asynchronously (init trigger); refresh shortly after changes
    private final Runnable mRefresh = new Runnable() {
        @Override public void run() { updateStatus(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.main);
        mEnable = (Switch) findViewById(R.id.enable);
        mLimit = (SeekBar) findViewById(R.id.limit);
        mLimitLabel = (TextView) findViewById(R.id.limit_label);
        mResumeLabel = (TextView) findViewById(R.id.resume_label);
        mStatus = (TextView) findViewById(R.id.status);

        mLimit.setMax((ChargeLimit.MAX - ChargeLimit.MIN) / ChargeLimit.STEP);
        mLimit.setProgress((ChargeLimit.chosen() - ChargeLimit.MIN) / ChargeLimit.STEP);
        mEnable.setChecked(ChargeLimit.isOn());
        updateLabels();

        mEnable.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton v, boolean on) { commit(); }
        });
        mLimit.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { updateLabels(); }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) { commit(); }
        });
    }

    private int pct() { return ChargeLimit.MIN + mLimit.getProgress() * ChargeLimit.STEP; }

    private void commit() {
        ChargeLimit.apply(mEnable.isChecked(), pct());
        TileService.requestListeningState(this, new ComponentName(this, LimitTileService.class));
        mHandler.removeCallbacks(mRefresh);
        mHandler.postDelayed(mRefresh, 1500);
        updateLabels();
    }

    private void updateLabels() {
        int p = pct();
        mLimitLabel.setText(getString(R.string.limit_label, p));
        mResumeLabel.setText(getString(R.string.resume_label, p - ChargeLimit.HYST));
        mLimit.setEnabled(true);
        updateStatus();
    }

    private void updateStatus() {
        int kernel = ChargeLimit.kernelValue();
        if (kernel < 0) {
            mStatus.setText(R.string.kernel_missing);
            mEnable.setEnabled(false);
            return;
        }
        StringBuilder sb = new StringBuilder();
        if (mBattery != null) {
            int level = mBattery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = mBattery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = mBattery.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
            boolean plugged = mBattery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            sb.append("Battery ").append(level * 100 / Math.max(scale, 1)).append("%\n");
            if (!plugged) {
                sb.append("Running on battery");
            } else if (status == BatteryManager.BATTERY_STATUS_CHARGING) {
                sb.append("Plugged in, charging");
            } else if (status == BatteryManager.BATTERY_STATUS_FULL) {
                sb.append("Plugged in, full");
            } else if (kernel > 0) {
                sb.append("Plugged in, charging paused by the limit");
            } else {
                sb.append("Plugged in, not charging");
            }
            sb.append('\n');
        }
        sb.append(kernel > 0 ? "Limit active: stops at " + kernel + "%" : "Limit off: charges to 100%");
        mStatus.setText(sb);
    }

    @Override protected void onResume() {
        super.onResume();
        mEnable.setChecked(ChargeLimit.isOn());
        mBattery = registerReceiver(mBatteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        updateStatus();
    }

    @Override protected void onPause() {
        super.onPause();
        unregisterReceiver(mBatteryReceiver);
        mHandler.removeCallbacks(mRefresh);
    }
}
