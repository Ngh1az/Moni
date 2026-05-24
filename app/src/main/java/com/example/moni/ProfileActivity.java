package com.example.moni;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        TextView txtName = findViewById(R.id.txtProfileName);
        TextView txtEmail = findViewById(R.id.txtProfileEmail);
        ShapeableImageView imgAvatar = findViewById(R.id.imgProfileAvatar);

        if (user != null) {
            txtName.setText(UserDisplay.name(user, this));
            txtEmail.setText(user.getEmail() != null ? user.getEmail() : "");
            AvatarLoader.load(imgAvatar, user);
        }
    }
}
