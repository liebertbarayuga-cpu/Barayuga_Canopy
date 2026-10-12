package com.example.barayuga;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.FirebaseApp;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String GREEN = "#1F3D1F";
    private static final String ORANGE = "#F2A93B";
    private static final String CHIP_TEXT = "#463F3A";

    private CardView[] chips;
    private CardView[] navItems;
    private final String[] navSelectedText = {"🏠 Home", "🙏 Prayer", "📅 Events", "👤 Profile"};
    private final String[] navIdleText = {"🏠", "🙏", "📅", "👤"};

    private View cardWorship, cardYouth, cardPrayerNight, weekScroll;
    private TextView tvEmpty, tvGreeting;
    private FirebaseAuth mAuth;

    @Override
    public void onStart() {
        super.onStart();
        // Check if user is signed in (non-null) on startup
        if (mAuth == null) {
            mAuth = FirebaseAuth.getInstance();
        }
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            Log.d("FIREBASE", "User is signed in: " + currentUser.getUid());
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check user session
        if (!UserManager.isLoggedIn(this)) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        setContentView(R.layout.activity);

        // Initialize Firebase
        FirebaseApp.initializeApp(this);
        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);

        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            Log.e("FIREBASE", "User is NOT authenticated!");
            auth.signInAnonymously().addOnCompleteListener(task -> testFirestoreConnection());
        } else {
            Log.d("FIREBASE", "User is authenticated!");
            Log.d("FIREBASE", "UID: " +
                    auth.getCurrentUser().getUid());
            testFirestoreConnection();
        }

        // Keep the top bar / bottom pill clear of the status & navigation bars.
        View root = findViewById(R.id.main);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        cardWorship = findViewById(R.id.cardWorship);
        cardYouth = findViewById(R.id.cardYouth);
        cardPrayerNight = findViewById(R.id.cardPrayerNight);
        weekScroll = findViewById(R.id.weekScroll);
        tvEmpty = findViewById(R.id.tvEmpty);
        tvGreeting = findViewById(R.id.tvGreeting);

        if (tvGreeting != null) {
            String userName = UserManager.getCurrentUserName(this);
            tvGreeting.setText(getString(R.string.greeting_format, userName));
        }

        setupTopBarAndHero();
        setupChips();
        setupEventCards();
        setupQuickLinks();
        setupBottomNav();
    }

    // ---------------------------------------------------------------- top bar + hero
    private void setupTopBarAndHero() {
        findViewById(R.id.btnLogout).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Logout")
                        .setMessage("Are you sure you want to log out of Canopy?")
                        .setPositiveButton("Logout", (d, w) -> performLogout())
                        .setNegativeButton("Cancel", null)
                        .show());

        findViewById(R.id.btnSearch).setOnClickListener(v -> {
            final EditText input = new EditText(this);
            input.setHint("Search devotions, events, groups");
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setSingleLine(true);
            new AlertDialog.Builder(this)
                    .setTitle("Search")
                    .setView(wrap(input))
                    .setPositiveButton("Search", (d, w) -> {
                        String q = input.getText().toString().trim();
                        toast(q.isEmpty() ? "Type something to search" : "Searching for \"" + q + "\"…");
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        findViewById(R.id.btnStartDevotion).setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Today's Devotion")
                        .setMessage("Take five quiet minutes today.\n\n"
                                + "1. Breathe and be still.\n"
                                + "2. Read a short passage.\n"
                                + "3. Pray for one person by name.")
                        .setPositiveButton("Done", (d, w) -> toast("Devotion complete. Well done!"))
                        .setNegativeButton("Later", null)
                        .show());
    }

    // ---------------------------------------------------------------- filter chips
    private void setupChips() {
        chips = new CardView[]{
                findViewById(R.id.chipAll),
                findViewById(R.id.chipDevotions),
                findViewById(R.id.chipEvents),
                findViewById(R.id.chipGiving)
        };
        for (int chipIdx = 0; chipIdx < chips.length; chipIdx++) {
            final int index = chipIdx;
            chips[chipIdx].setOnClickListener(v -> selectChip(index));
        }
        selectChip(0);
    }

    private void selectChip(int selected) {
        for (int chipIdx = 0; chipIdx < chips.length; chipIdx++) {
            boolean on = (chipIdx == selected);
            chips[chipIdx].setCardBackgroundColor(Color.parseColor(on ? GREEN : "#FFFFFF"));
            TextView label = (TextView) chips[chipIdx].getChildAt(0);
            label.setTextColor(Color.parseColor(on ? "#FFFFFF" : CHIP_TEXT));
        }

        boolean showWorship = (selected == 0 || selected == 1);
        boolean showYouth = (selected == 0 || selected == 2);
        boolean showPrayer = (selected == 0 || selected == 1);

        cardWorship.setVisibility(showWorship ? View.VISIBLE : View.GONE);
        cardYouth.setVisibility(showYouth ? View.VISIBLE : View.GONE);
        cardPrayerNight.setVisibility(showPrayer ? View.VISIBLE : View.GONE);

        boolean empty = (selected == 3);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        weekScroll.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ---------------------------------------------------------------- "This Week" cards
    private void setupEventCards() {
        cardWorship.setOnClickListener(v ->
                showEvent("Morning Worship", "Sunday · 9:00 AM\nMain Hall", "Remind me"));
        cardYouth.setOnClickListener(v ->
                showEvent("Youth Night", "Wednesday · 6:30 PM\nFellowship Room", "Remind me"));
        cardPrayerNight.setOnClickListener(v ->
                showEvent("Prayer Night", "Friday · 7:00 PM\nChapel", "Remind me"));
    }

    private void showEvent(String title, String details, String actionLabel) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(details)
                .setPositiveButton(actionLabel, (d, w) -> toast("Reminder set for " + title))
                .setNegativeButton("Close", null)
                .show();
    }

    // ---------------------------------------------------------------- quick links
    private void setupQuickLinks() {
        findViewById(R.id.rowPrayer).setOnClickListener(v -> showPrayerRequestDialog());

        findViewById(R.id.rowGroups).setOnClickListener(v -> {
            final String[] groups = {"Young Adults", "Families", "Prayer Circle", "Bible Study"};
            new AlertDialog.Builder(this)
                    .setTitle("Find a Small Group")
                    .setItems(groups, (d, which) -> toast("Request sent to join " + groups[which]))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        findViewById(R.id.rowVolunteer).setOnClickListener(v -> {
            final String[] teams = {"Welcome Team", "Music Team", "Kids Ministry", "Media Team"};
            new AlertDialog.Builder(this)
                    .setTitle("Sign up to serve")
                    .setItems(teams, (d, which) -> toast("Thank you! Signed up for " + teams[which]))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        findViewById(R.id.rowGive).setOnClickListener(v -> {
            final String[] funds = {"Tithe", "Offering", "Mission Fund", "Building Fund"};
            new AlertDialog.Builder(this)
                    .setTitle("Give Online (Canopy)")
                    .setItems(funds, (d, which) -> toast("Thank you! Contribution sent to " + funds[which]))
                    .setNeutralButton("Refund Policy", (d, w) ->
                            showPolicyDialog(getString(R.string.refund_policy_title), getString(R.string.refund_policy_text)))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void showPrayerRequestDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText etTitle = new EditText(this);
        etTitle.setHint("Subject / Title");
        etTitle.setSingleLine(true);
        etTitle.setInputType(InputType.TYPE_CLASS_TEXT);

        final EditText etDetails = new EditText(this);
        etDetails.setHint("Write your request details...");
        etDetails.setMinLines(3);
        etDetails.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        container.addView(etTitle);
        container.addView(etDetails);

        new AlertDialog.Builder(this)
                .setTitle("Prayer Requests (Firebase)")
                .setView(container)
                .setPositiveButton("Submit", (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    String details = etDetails.getText().toString().trim();

                    if (title.isEmpty() || details.isEmpty()) {
                        toast("Please fill out both the title and details.");
                        return;
                    }

                    saveRecordToFirebase(title, details, etTitle, etDetails);
                })
                .setNeutralButton("View Records", (d, w) -> fetchRecordsFromFirebase())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveRecordToFirebase(String title, String details, EditText field1, EditText field2) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> record = new HashMap<>();
        record.put("title", title);
        record.put("details", details);
        record.put("userName", UserManager.getCurrentUserName(this));
        record.put("userEmail", UserManager.getCurrentUserEmail(this));
        record.put("timestamp", System.currentTimeMillis());

        db.collection("prayer_requests")
                .add(record)
                .addOnSuccessListener(documentReference -> {
                    toast("Record saved to Firebase successfully!");
                    if (field1 != null) field1.setText("");
                    if (field2 != null) field2.setText("");
                })
                .addOnFailureListener(e -> {
                    Log.e("FIREBASE", "Save failed: " + e.getMessage(), e);
                    toast("Failed to save record to Firebase: " + e.getMessage());
                });
    }

    private void fetchRecordsFromFirebase() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("prayer_requests")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Firebase Records")
                                .setMessage("No records found in Firebase database.")
                                .setPositiveButton("OK", null)
                                .show();
                        return;
                    }

                    StringBuilder sb = new StringBuilder();
                    int count = 1;
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String title = doc.getString("title");
                        String details = doc.getString("details");
                        String author = doc.getString("userName");
                        sb.append(count++).append(". ").append(title != null ? title : "Untitled")
                                .append("\n   ").append(details != null ? details : "")
                                .append("\n   By: ").append(author != null ? author : "Anonymous")
                                .append("\n\n");
                    }

                    new AlertDialog.Builder(this)
                            .setTitle("Retrieved Firebase Records (" + queryDocumentSnapshots.size() + ")")
                            .setMessage(sb.toString().trim())
                            .setPositiveButton("Close", null)
                            .show();
                })
                .addOnFailureListener(e -> {
                    Log.e("FIREBASE", "Fetch failed: " + e.getMessage(), e);
                    new AlertDialog.Builder(this)
                            .setTitle("Loading Error")
                            .setMessage("Failed to load records from Firebase: " + e.getMessage())
                            .setPositiveButton("Close", null)
                            .show();
                });
    }

    // ---------------------------------------------------------------- bottom nav
    private void setupBottomNav() {
        navItems = new CardView[]{
                findViewById(R.id.navHome),
                findViewById(R.id.navPrayer),
                findViewById(R.id.navEvents),
                findViewById(R.id.navProfile)
        };
        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            navItems[i].setOnClickListener(v -> {
                selectNav(index);
                if (index == 1) {
                    showPrayerRequestDialog();
                } else if (index == 2) {
                    selectChip(2);
                    toast("Showing this week's events");
                } else if (index == 3) {
                    showProfileDialog();
                } else {
                    selectChip(0);
                }
            });
        }
        selectNav(0);
    }

    private void selectNav(int selected) {
        for (int i = 0; i < navItems.length; i++) {
            boolean on = (i == selected);
            navItems[i].setCardBackgroundColor(on ? Color.parseColor(ORANGE) : Color.TRANSPARENT);
            TextView label = (TextView) navItems[i].getChildAt(0);
            label.setText(on ? navSelectedText[i] : navIdleText[i]);
            label.setTextSize(on ? 14 : 20);
            label.setTextColor(Color.parseColor(on ? GREEN : "#FFFFFF"));
        }
    }

    private void testFirestoreConnection() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> data = new HashMap<>();
        data.put("message", "Firebase Connected!");
        data.put("project", "canopy-8caeb");
        data.put("user_account", "liebert.barayuga@hcdc.edu.ph");

        db.collection("connection_test")
                .document("test")
                .set(data)
                .addOnSuccessListener(unused -> Log.d("FIREBASE", "Firebase connection successful!"))
                .addOnFailureListener(e -> Log.e("FIREBASE", "Connection failed: " + e.getMessage()));
    }

    private void showProfileDialog() {
        String name = UserManager.getCurrentUserName(this);
        final String[] options = {
                getString(R.string.privacy_policy_title),
                getString(R.string.terms_title),
                getString(R.string.cookie_policy_title),
                getString(R.string.refund_policy_title),
                getString(R.string.business_info_title),
                getString(R.string.logout)
        };
        new AlertDialog.Builder(this)
                .setTitle("Profile (" + name + ")")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showPolicyDialog(getString(R.string.privacy_policy_title), getString(R.string.privacy_policy_text));
                            break;
                        case 1:
                            showPolicyDialog(getString(R.string.terms_title), getString(R.string.terms_text));
                            break;
                        case 2:
                            showPolicyDialog(getString(R.string.cookie_policy_title), getString(R.string.cookie_policy_text));
                            break;
                        case 3:
                            showPolicyDialog(getString(R.string.refund_policy_title), getString(R.string.refund_policy_text));
                            break;
                        case 4:
                            showPolicyDialog(getString(R.string.business_info_title), getString(R.string.business_info_text));
                            break;
                        case 5:
                            performLogout();
                            break;
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showPolicyDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }

    private void performLogout() {
        UserManager.logout(this);
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // ---------------------------------------------------------------- helpers
    private FrameLayout wrap(View child) {
        // Adds side padding around an EditText inside a dialog.
        FrameLayout container = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(child);
        return container;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}