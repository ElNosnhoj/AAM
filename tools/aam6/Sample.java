package dev.aam.wrapper;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;

// Ordinary Android screens with no reference to the wrapper.
public final class Sample extends Activity {
    public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setId(1);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(24, 12, 24, 12);
        EditText input = new EditText(this);
        input.setId(2);
        input.setHint("Playlist name");
        input.setSingleLine();
        list.addView(input);
        for (int i = 1; i <= 40; i++) {
            Button item = new Button(this);
            String name = "Track " + i;
            item.setText(name);
            item.setAllCaps(false);
            item.setOnClickListener(v -> startActivity(new Intent(this, Detail.class)
                    .putExtra("track", name + " / " + input.getText())));
            list.addView(item);
        }
        scroll.addView(list);
        setContentView(scroll);
    }

    public static final class Detail extends Activity {
        public void onCreate(Bundle state) {
            super.onCreate(state);
            Button back = new Button(this);
            back.setText(getIntent().getStringExtra("track"));
            back.setAllCaps(false);
            back.setOnClickListener(v -> finish());
            setContentView(back);
        }
    }
}
