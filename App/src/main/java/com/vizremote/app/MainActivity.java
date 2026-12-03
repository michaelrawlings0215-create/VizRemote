package com.vizremote.app;

import com.vizremote.R;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

public class MainActivity extends AppCompatActivity {

    private TextView status;
    private TextView connectionDot;
    private EditText ipAddress;
    private EditText pinCode;
    private LinearLayout pairingPanel;
    private ScrollView screenRoot;

    private SharedPreferences prefs;

    private final Handler mainHandler =
            new Handler(Looper.getMainLooper());

    private int pairingToken = 0;
    private int challengeType = 1;

    private String authToken = "";

    private static final String DEVICE_ID = "vizremote-android";
    private static final String DEVICE_NAME = "VizRemote";
    private static final String PREFS = "VizRemotePrefs";

    private static final String COFFEE_URL =
            "https://buymeacoffee.com/saascuba";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        screenRoot = findViewById(R.id.screenRoot);
        status = findViewById(R.id.status);
        connectionDot = findViewById(R.id.connectionDot);
        ipAddress = findViewById(R.id.ipAddress);
        pinCode = findViewById(R.id.pinCode);
        pairingPanel = findViewById(R.id.pairingPanel);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        showBuildNumber();
        applySavedBackground();

        String savedIp =
                prefs.getString(
                        "tv_ip",
                        ""
                );

        authToken =
                prefs.getString(
                        "auth_token",
                        ""
                );

        ipAddress.setText(savedIp);

        Button connectButton = findViewById(R.id.connectButton);
        Button submitPinButton = findViewById(R.id.submitPinButton);
        Button settingsButton = findViewById(R.id.settingsButton);
        Button aboutButton = findViewById(R.id.aboutButton);
        Button supportButton = findViewById(R.id.supportButton);

        Button bgBlackButton = findViewById(R.id.bgBlackButton);
        Button bgCharcoalButton = findViewById(R.id.bgCharcoalButton);
        Button bgBlueButton = findViewById(R.id.bgBlueButton);

        Switch keepAwakeSwitch =
                findViewById(R.id.keepAwakeSwitch);

        boolean keepAwake =
                prefs.getBoolean(
                        "keep_awake",
                        true
                );

        keepAwakeSwitch.setChecked(keepAwake);
        applyKeepAwake(keepAwake);

        keepAwakeSwitch.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    haptic(buttonView);

                    prefs.edit()
                            .putBoolean(
                                    "keep_awake",
                                    isChecked
                            )
                            .apply();

                    applyKeepAwake(isChecked);
                }
        );

        connectButton.setOnClickListener(v -> {
            haptic(v);
            startPairing();
        });

        submitPinButton.setOnClickListener(v -> {
            haptic(v);
            submitPin();
        });

        settingsButton.setOnClickListener(v -> {

            haptic(v);

            if (pairingPanel.getVisibility() == View.VISIBLE) {

                showSettingsMenu();

            } else {

                pairingPanel.setVisibility(View.VISIBLE);
            }
        });

        bgBlackButton.setOnClickListener(v -> {
            haptic(v);
            setBackground("#07090B");
        });

        bgCharcoalButton.setOnClickListener(v -> {
            haptic(v);
            setBackground("#20252A");
        });

        bgBlueButton.setOnClickListener(v -> {
            haptic(v);
            setBackground("#102A43");
        });

        aboutButton.setOnClickListener(v -> {
            haptic(v);
            showAbout();
        });

        supportButton.setOnClickListener(v -> {
            haptic(v);
            openBuyMeACoffee();
        });

        Button powerButton =
                findViewById(R.id.powerButton);

        powerButton.setOnClickListener(v -> {
            haptic(v);
            smartPower();
        });

        wireRemoteButton(R.id.inputButton, "Input", 7, 1);

        wireRemoteButton(R.id.upButton, "Up", 3, 8);
        wireRemoteButton(R.id.downButton, "Down", 3, 0);
        wireRemoteButton(R.id.leftButton, "Left", 3, 1);
        wireRemoteButton(R.id.rightButton, "Right", 3, 7);
        wireRemoteButton(R.id.okButton, "OK", 3, 2);

        wireRemoteButton(R.id.backButton, "Back", 4, 0);
        wireRemoteButton(R.id.menuButton, "Menu", 4, 1);
        wireRemoteButton(R.id.homeButton, "Home", 4, 3);

        wireRemoteButton(R.id.volDownButton, "Volume -", 5, 0);
        wireRemoteButton(R.id.volUpButton, "Volume +", 5, 1);
        wireRemoteButton(R.id.muteButton, "Mute", 5, 4);

        wireRemoteButton(R.id.chDownButton, "Channel -", 8, 0);
        wireRemoteButton(R.id.chUpButton, "Channel +", 8, 1);

        if (!authToken.isEmpty()) {

            setConnectionState(true);
            pairingPanel.setVisibility(View.GONE);

        } else {

            setConnectionState(false);
            pairingPanel.setVisibility(View.VISIBLE);
        }
    }

    private void applyKeepAwake(boolean enabled) {

        if (enabled) {

            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            );

        } else {

            getWindow().clearFlags(
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            );
        }
    }

    private void showSettingsMenu() {

        String mac =
                prefs.getString(
                        "tv_mac",
                        ""
                );

        String macLabel =
                mac.isEmpty()
                        ? "Set TV MAC address"
                        : "TV MAC: " + mac;

        String[] options = {
                "Hide settings",
                "Forget TV / Re-pair",
                macLabel
        };

        new AlertDialog.Builder(this)
                .setTitle("Settings")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {

                        pairingPanel.setVisibility(View.GONE);

                    } else if (which == 1) {

                        confirmForgetTv();

                    } else if (which == 2) {

                        showMacDialog();
                    }
                })
                .show();
    }

    private void showMacDialog() {

        final EditText input =
                new EditText(this);

        input.setHint("AA:BB:CC:DD:EE:FF");
        input.setSingleLine(true);
        input.setInputType(
                InputType.TYPE_CLASS_TEXT
        );

        input.setText(
                prefs.getString(
                        "tv_mac",
                        ""
                )
        );

        new AlertDialog.Builder(this)
                .setTitle("TV MAC address")
                .setMessage(
                        "Enter the TV's Wi-Fi MAC address.\n\n" +
                                "This is used only to wake the TV."
                )
                .setView(input)
                .setNegativeButton(
                        "Cancel",
                        null
                )
                .setPositiveButton(
                        "Save",
                        (dialog, which) -> {

                            String mac =
                                    input.getText()
                                            .toString()
                                            .trim()
                                            .toUpperCase(Locale.US);

                            if (isValidMac(mac)) {

                                prefs.edit()
                                        .putString(
                                                "tv_mac",
                                                mac
                                        )
                                        .apply();

                                status.setText(
                                        "TV MAC saved"
                                );

                            } else {

                                status.setText(
                                        "Invalid MAC address"
                                );
                            }
                        }
                )
                .show();
    }

    private boolean isValidMac(String mac) {

        return mac.matches(
                "^([0-9A-F]{2}[:-]){5}[0-9A-F]{2}$"
        );
    }

    private void smartPower() {

        if (authToken.isEmpty()) {

            setConnectionState(false);
            pairingPanel.setVisibility(View.VISIBLE);

            status.setText(
                    "Pair TV first"
            );

            return;
        }

        status.setText(
                "Checking TV..."
        );

        new Thread(() -> {

            boolean reachable =
                    isTvApiReachable();

            if (reachable) {

                mainHandler.post(() ->
                        status.setText("Power off")
                );

                sendKey(
                        "Power off",
                        11,
                        0
                );

            } else {

                wakeTv();
            }

        }).start();
    }

    private boolean isTvApiReachable() {

        String ip =
                ipAddress
                        .getText()
                        .toString()
                        .trim();

        try {

            trustLocalCertificate();

            URL url =
                    new URL(
                            "https://" +
                                    ip +
                                    ":7345/state/device/power_mode"
                    );

            HttpsURLConnection connection =
                    (HttpsURLConnection)
                            url.openConnection();

            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "AUTH",
                    authToken
            );

            connection.setConnectTimeout(1500);
            connection.setReadTimeout(1500);

            connection.setHostnameVerifier(
                    (hostname, session) -> true
            );

            int responseCode =
                    connection.getResponseCode();

            connection.disconnect();

            return responseCode >= 200 &&
                    responseCode < 300;

        } catch (Exception e) {

            return false;
        }
    }

    private void wakeTv() {

        String mac =
                prefs.getString(
                        "tv_mac",
                        ""
                );

        if (!isValidMac(mac)) {

            mainHandler.post(() -> {

                status.setText(
                        "Set TV MAC in Settings"
                );

                pairingPanel.setVisibility(
                        View.VISIBLE
                );

                showMacDialog();
            });

            return;
        }

        mainHandler.post(() -> {

            connectionDot.setTextColor(
                    Color.parseColor("#F2B84B")
            );

            status.setText(
                    "Waking TV..."
            );
        });

        try {

            sendWakeOnLan(mac);

        } catch (Exception e) {

            mainHandler.post(() -> {

                connectionDot.setTextColor(
                        Color.parseColor("#D64747")
                );

                status.setText(
                        "Wake failed"
                );
            });

            return;
        }

        for (int attempt = 1; attempt <= 6; attempt++) {

            try {

                Thread.sleep(1500);

            } catch (InterruptedException ignored) {
            }

            if (isTvApiReachable()) {

                sendKey(
                        "Power on",
                        11,
                        1
                );

                mainHandler.post(() -> {

                    connectionDot.setTextColor(
                            Color.parseColor("#41C96B")
                    );

                    status.setText(
                            "TV powered on"
                    );
                });

                return;
            }

            try {

                sendWakeOnLan(mac);

            } catch (Exception ignored) {
            }
        }

        mainHandler.post(() -> {

            connectionDot.setTextColor(
                    Color.parseColor("#D64747")
            );

            status.setText(
                    "TV did not wake"
            );
        });
    }

    private void sendWakeOnLan(String mac)
            throws Exception {

        String clean =
                mac.replace(":", "")
                        .replace("-", "");

        byte[] macBytes =
                new byte[6];

        for (int i = 0; i < 6; i++) {

            int index =
                    i * 2;

            macBytes[i] =
                    (byte) Integer.parseInt(
                            clean.substring(
                                    index,
                                    index + 2
                            ),
                            16
                    );
        }

        byte[] packet =
                new byte[6 + 16 * 6];

        for (int i = 0; i < 6; i++) {

            packet[i] =
                    (byte) 0xFF;
        }

        for (int i = 6;
             i < packet.length;
             i += macBytes.length) {

            System.arraycopy(
                    macBytes,
                    0,
                    packet,
                    i,
                    macBytes.length
            );
        }

        InetAddress address =
                InetAddress.getByName(
                        "255.255.255.255"
                );

        DatagramPacket datagram =
                new DatagramPacket(
                        packet,
                        packet.length,
                        address,
                        9
                );

        DatagramSocket socket =
                new DatagramSocket();

        socket.setBroadcast(true);
        socket.send(datagram);
        socket.close();
    }

    private void confirmForgetTv() {

        new AlertDialog.Builder(this)
                .setTitle("Forget TV?")
                .setMessage(
                        "This will remove the saved pairing token.\n\n" +
                                "You will need to pair with the TV again."
                )
                .setNegativeButton(
                        "Cancel",
                        null
                )
                .setPositiveButton(
                        "Forget TV",
                        (dialog, which) -> forgetTv()
                )
                .show();
    }

    private void forgetTv() {

        authToken = "";
        pairingToken = 0;

        prefs.edit()
                .remove("auth_token")
                .apply();

        pinCode.setText("");

        pairingPanel.setVisibility(
                View.VISIBLE
        );

        setConnectionState(false);

        status.setText(
                "TV forgotten - tap Connect / Pair"
        );
    }

    private void haptic(View view) {

        view.performHapticFeedback(
                HapticFeedbackConstants.LONG_PRESS,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
        );
    }

    private void setConnectionState(boolean connected) {

        if (connected) {

            connectionDot.setTextColor(
                    Color.parseColor("#41C96B")
            );

            status.setText(
                    "TV connected"
            );

        } else {

            connectionDot.setTextColor(
                    Color.parseColor("#D64747")
            );

            status.setText(
                    "TV disconnected"
            );
        }
    }

    private void showBuildNumber() {

        TextView buildInfo = findViewById(R.id.buildInfo);

        try {
            long updateTime =
                    getPackageManager()
                            .getPackageInfo(getPackageName(), 0)
                            .lastUpdateTime;

            String buildNumber =
                    new SimpleDateFormat(
                            "MMdd-HHmmss",
                            Locale.US
                    ).format(new Date(updateTime));

            buildInfo.setText(
                    "Installed " + buildNumber
            );

        } catch (Exception e) {
            buildInfo.setText("Build unknown");
        }
    }
     private void setBackground(String color) {

        screenRoot.setBackgroundColor(
                Color.parseColor(color)
        );

        prefs.edit()
                .putString(
                        "screen_bg",
                        color
                )
                .apply();

        status.setText(
                "Background updated"
        );
    }

    private void applySavedBackground() {

        String color =
                prefs.getString(
                        "screen_bg",
                        "#07090B"
                );

        screenRoot.setBackgroundColor(
                Color.parseColor(color)
        );
    }

    private void showAbout() {

        new AlertDialog.Builder(this)
                .setTitle("VizRemote")
                .setMessage(
                        "Ad-free local Wi-Fi remote for Vizio SmartCast TVs.\n\n" +

                                "Supported TVs:\n" +
                                "• Vizio SmartCast TVs with local network control\n" +
                                "• Tested with Vizio V4K50M-0809\n" +
                                "• Phone and TV must be on the same Wi-Fi network\n\n" +

                                "Power-on requires Quick Start mode and the TV's Wi-Fi MAC address.\n\n" +

                                "Some older Vizio and non-SmartCast TVs may not be compatible.\n\n" +

                                "Version 0.1"
                )
                .setPositiveButton(
                        "OK",
                        null
                )
                .show();
    }

    private void openBuyMeACoffee() {

        try {

            Intent intent =
                    new Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse(COFFEE_URL)
                    );

            startActivity(intent);

        } catch (Exception e) {

            new AlertDialog.Builder(this)
                    .setTitle("Buy me a coffee")
                    .setMessage(
                            "Unable to open the support page."
                    )
                    .setPositiveButton(
                            "OK",
                            null
                    )
                    .show();
        }
    }

    private void startPairing() {

        String ip =
                ipAddress
                        .getText()
                        .toString()
                        .trim();

        if (ip.isEmpty()) {

            status.setText(
                    "Enter TV IP address"
            );

            return;
        }

        prefs.edit()
                .putString(
                        "tv_ip",
                        ip
                )
                .apply();

        status.setText(
                "Starting pairing..."
        );

        new Thread(() -> {

            try {

                trustLocalCertificate();

                URL url =
                        new URL(
                                "https://" +
                                        ip +
                                        ":7345/pairing/start"
                        );

                HttpsURLConnection connection =
                        (HttpsURLConnection)
                                url.openConnection();

                connection.setRequestMethod("PUT");

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setDoOutput(true);

                connection.setHostnameVerifier(
                        (hostname, session) -> true
                );

                JSONObject body =
                        new JSONObject();

                body.put(
                        "DEVICE_NAME",
                        DEVICE_NAME
                );

                body.put(
                        "DEVICE_ID",
                        DEVICE_ID
                );

                try (
                        OutputStream os =
                                connection.getOutputStream()
                ) {

                    os.write(
                            body.toString()
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );
                }

                int responseCode =
                        connection.getResponseCode();

                String response =
                        readResponse(
                                connection,
                                responseCode
                        );

                connection.disconnect();

                JSONObject json =
                        new JSONObject(response);

                JSONObject item =
                        json.optJSONObject("ITEM");

                if (item != null) {

                    pairingToken =
                            item.optInt(
                                    "PAIRING_REQ_TOKEN",
                                    0
                            );

                    challengeType =
                            item.optInt(
                                    "CHALLENGE_TYPE",
                                    1
                            );
                }

                mainHandler.post(() -> {

                    if (pairingToken != 0) {

                        status.setText(
                                "Enter PIN shown on TV"
                        );

                    } else {

                        setConnectionState(false);

                        status.setText(
                                "Pairing failed"
                        );
                    }
                });

            } catch (Exception e) {

                setDisconnectedError(
                        "Pairing error",
                        e
                );
            }

        }).start();
    }

    private void submitPin() {

        String ip =
                ipAddress
                        .getText()
                        .toString()
                        .trim();

        String pin =
                pinCode
                        .getText()
                        .toString()
                        .trim();

        if (pairingToken == 0) {

            status.setText(
                    "Tap Connect / Pair first"
            );

            return;
        }

        if (pin.isEmpty()) {

            status.setText(
                    "Enter the TV PIN"
            );

            return;
        }

        status.setText(
                "Completing pairing..."
        );

        new Thread(() -> {

            try {

                trustLocalCertificate();

                URL url =
                        new URL(
                                "https://" +
                                        ip +
                                        ":7345/pairing/pair"
                        );

                HttpsURLConnection connection =
                        (HttpsURLConnection)
                                url.openConnection();

                connection.setRequestMethod("PUT");

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setDoOutput(true);

                connection.setHostnameVerifier(
                        (hostname, session) -> true
                );

                JSONObject body =
                        new JSONObject();

                body.put(
                        "DEVICE_ID",
                        DEVICE_ID
                );

                body.put(
                        "CHALLENGE_TYPE",
                        challengeType
                );

                body.put(
                        "RESPONSE_VALUE",
                        pin
                );

                body.put(
                        "PAIRING_REQ_TOKEN",
                        pairingToken
                );

                try (
                        OutputStream os =
                                connection.getOutputStream()
                ) {

                    os.write(
                            body.toString()
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );
                }

                int responseCode =
                        connection.getResponseCode();

                String response =
                        readResponse(
                                connection,
                                responseCode
                        );

                connection.disconnect();

                JSONObject json =
                        new JSONObject(response);

                JSONObject item =
                        json.optJSONObject("ITEM");

                if (item != null) {

                    authToken =
                            item.optString(
                                    "AUTH_TOKEN",
                                    ""
                            );
                }

                mainHandler.post(() -> {

                    if (!authToken.isEmpty()) {

                        prefs.edit()
                                .putString(
                                        "auth_token",
                                        authToken
                                )
                                .putString(
                                        "tv_ip",
                                        ip
                                )
                                .apply();

                        pinCode.setText("");

                        pairingPanel.setVisibility(
                                View.GONE
                        );

                        setConnectionState(true);

                    } else {

                        setConnectionState(false);

                        status.setText(
                                "Pairing failed"
                        );
                    }
                });

            } catch (Exception e) {

                setDisconnectedError(
                        "Pairing error",
                        e
                );
            }

        }).start();
    }

    private void wireRemoteButton(
            int buttonId,
            String name,
            int codeSet,
            int code
    ) {

        Button button =
                findViewById(buttonId);

        button.setOnClickListener(v -> {

            haptic(v);

            sendKey(
                    name,
                    codeSet,
                    code
            );
        });
    }

    private void sendKey(
            String name,
            int codeSet,
            int code
    ) {

        if (authToken.isEmpty()) {

            setConnectionState(false);

            pairingPanel.setVisibility(
                    View.VISIBLE
            );

            return;
        }

        String ip =
                ipAddress
                        .getText()
                        .toString()
                        .trim();

        new Thread(() -> {

            try {

                trustLocalCertificate();

                URL url =
                        new URL(
                                "https://" +
                                        ip +
                                        ":7345/key_command/"
                        );

                HttpsURLConnection connection =
                        (HttpsURLConnection)
                                url.openConnection();

                connection.setRequestMethod("PUT");

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "AUTH",
                        authToken
                );

                connection.setConnectTimeout(4000);
                connection.setReadTimeout(4000);
                connection.setDoOutput(true);

                connection.setHostnameVerifier(
                        (hostname, session) -> true
                );

                JSONObject key =
                        new JSONObject();

                key.put(
                        "CODESET",
                        codeSet
                );

                key.put(
                        "CODE",
                        code
                );

                key.put(
                        "ACTION",
                        "KEYPRESS"
                );

                JSONArray keyList =
                        new JSONArray();

                keyList.put(key);

                JSONObject body =
                        new JSONObject();

                body.put(
                        "KEYLIST",
                        keyList
                );

                try (
                        OutputStream os =
                                connection.getOutputStream()
                ) {

                    os.write(
                            body.toString()
                                    .getBytes(
                                            StandardCharsets.UTF_8
                                    )
                    );
                }

                int responseCode =
                        connection.getResponseCode();

                connection.disconnect();

                mainHandler.post(() -> {

                    if (
                            responseCode >= 200 &&
                                    responseCode < 300
                    ) {

                        connectionDot.setTextColor(
                                Color.parseColor("#41C96B")
                        );

                        status.setText(name);

                    } else {

                        setConnectionState(false);
                    }
                });

            } catch (Exception e) {

                setDisconnectedError(
                        name + " error",
                        e
                );
            }

        }).start();
    }

    private String readResponse(
            HttpsURLConnection connection,
            int responseCode
    ) throws Exception {

        BufferedReader reader;

        if (
                responseCode >= 200 &&
                        responseCode < 400
        ) {

            reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    connection.getInputStream()
                            )
                    );

        } else {

            reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    connection.getErrorStream()
                            )
                    );
        }

        StringBuilder response =
                new StringBuilder();

        String line;

        while (
                (line = reader.readLine()) != null
        ) {

            response.append(line);
        }

        reader.close();

        return response.toString();
    }

    private void trustLocalCertificate()
            throws Exception {

        TrustManager[] trustAllCerts =
                new TrustManager[]{

                        new X509TrustManager() {

                            public java.security.cert.X509Certificate[]
                            getAcceptedIssuers() {

                                return new java.security.cert.X509Certificate[0];
                            }

                            public void checkClientTrusted(
                                    java.security.cert.X509Certificate[] certs,
                                    String authType
                            ) {
                            }

                            public void checkServerTrusted(
                                    java.security.cert.X509Certificate[] certs,
                                    String authType
                            ) {
                            }
                        }
                };

        SSLContext sslContext =
                SSLContext.getInstance("TLS");

        sslContext.init(
                null,
                trustAllCerts,
                new java.security.SecureRandom()
        );

        HttpsURLConnection
                .setDefaultSSLSocketFactory(
                        sslContext.getSocketFactory()
                );
    }

    private void setDisconnectedError(
            String title,
            Exception e
    ) {

        mainHandler.post(() -> {

            connectionDot.setTextColor(
                    Color.parseColor("#D64747")
            );

            status.setText(
                    title +
                            ": " +
                            e.getClass().getSimpleName()
            );
        });
    }
}