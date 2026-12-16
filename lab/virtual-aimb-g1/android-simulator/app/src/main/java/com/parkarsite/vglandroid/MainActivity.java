package com.parkarsite.vglandroid;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Explicitly non-production, offline simulator only. No permission request. */
public final class MainActivity extends Activity {
    private TextView status;
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        var root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int px=(int)(24*getResources().getDisplayMetrics().density);
        root.setPadding(px,px,px,px);
        var title=new TextView(this);
        title.setText(R.string.lab_title);
        title.setTextSize(22);
        root.addView(title);
        var note=new TextView(this);
        note.setText(R.string.lab_note);
        root.addView(note);
        status=new TextView(this);
        status.setText(R.string.idle);
        root.addView(status);
        var run=new Button(this);
        run.setText(R.string.run_check);
        run.setOnClickListener(v->{
            run.setEnabled(false);
            status.setText(R.string.checking);
            new Thread(()->{
                String text;
                try{
                    var result=AndroidHarnessController.run(getApplicationContext());
                    text=getString(result.allPassed()?R.string.check_pass:R.string.check_fail,
                            result.summary());
                }catch(Exception error){text=getString(R.string.check_error);}
                final String output=text;
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed()){
                        status.setText(output);
                        run.setEnabled(true);
                    }
                });
            },"vgl-local-offline-check").start();
        });
        root.addView(run);
        setContentView(root);
    }
}
