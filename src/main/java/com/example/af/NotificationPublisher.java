package com.example.af;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.content.pm.PackageManager;
import androidx.core.content.ContextCompat;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

public class NotificationPublisher extends BroadcastReceiver {

    public static final String TAG = "NotificationPublisher";

    @Override
    public void onReceive(Context context, Intent intent) {
        String nomeMedicamento = intent.getStringExtra("NOME_MEDICAMENTO");
        String horarioMedicamento = intent.getStringExtra("HORARIO_MEDICAMENTO");
        String channelId = intent.getStringExtra("NOTIFICATION_CHANNEL_ID");

        Log.d(TAG, "Alarme recebido para: " + nomeMedicamento + " em " + horarioMedicamento);

        int notificationId = nomeMedicamento.hashCode();

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("⏰ Lembrete de Medicamento!")
                .setContentText("Hora de tomar o seu: " + nomeMedicamento + " (às " + horarioMedicamento + ")")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);


        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "Permissão POST_NOTIFICATIONS não concedida. Notificação não exibida.");
                return;
            }
        }

        notificationManager.notify(notificationId, builder.build());
    }
}