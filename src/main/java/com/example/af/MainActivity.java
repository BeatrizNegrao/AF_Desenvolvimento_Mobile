package com.example.af;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String CHANNEL_ID = "MEDICAMENTO_CHANNEL";
    private static final int PERMISSION_REQUEST_CODE = 1001;
    private FirebaseFirestore db;
    private CollectionReference medicamentosRef;
    private ListenerRegistration firestoreListener;

    private EditText nomeEditText, descricaoEditText, horarioEditText;
    private CheckBox consumidoCheckBox;
    private Button adicionarButton;
    private ListView remediosListView;

    private ArrayAdapter<String> remedioAdapter;
    private List<String> remediosNomesFormatados;
    private List<Remedio> remediosList;

    private String remedioIdParaEditar = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        medicamentosRef = db.collection("medicamentos");

        nomeEditText = findViewById(R.id.editTextText);
        descricaoEditText = findViewById(R.id.editTextText2);
        horarioEditText = findViewById(R.id.editTextText3);
        consumidoCheckBox = findViewById(R.id.checkBox);
        adicionarButton = findViewById(R.id.button);
        remediosListView = findViewById(R.id.listViewRemedios);

        remediosNomesFormatados = new ArrayList<>();
        remediosList = new ArrayList<>();
        remedioAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, remediosNomesFormatados);
        remediosListView.setAdapter(remedioAdapter);


        adicionarButton.setOnClickListener(v -> salvarOuAtualizarRemedio());
        // click curto
        remediosListView.setOnItemClickListener((parent, view, position, id) -> {
            Remedio remedio = remediosList.get(position);
            remedioIdParaEditar = remedio.getId();
            nomeEditText.setText(remedio.getNome());
            descricaoEditText.setText(remedio.getDescricao());
            horarioEditText.setText(remedio.getHorario());
            consumidoCheckBox.setChecked(remedio.getConsumido() != null && remedio.getConsumido());

            adicionarButton.setText("Atualizar");
            Toast.makeText(MainActivity.this, "Editando: " + remedio.getNome(), Toast.LENGTH_SHORT).show();
        });
        // click longo
        remediosListView.setOnItemLongClickListener((parent, view, position, id) -> {
            String remedioId = remediosList.get(position).getId();
            String nomeRemedio = remediosList.get(position).getNome();

            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Excluir Medicamento")
                    .setMessage("Tem certeza que deseja excluir o medicamento " + nomeRemedio + "?")
                    .setPositiveButton("Sim", (dialog, which) -> {
                        excluirRemedio(remedioId);
                    })
                    .setNegativeButton("Não", null)
                    .show();

            return true;
        });

        setupFirestoreListener();

        createNotificationChannel();

        requestNotificationPermission();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permissão de Notificação concedida.");
            } else {
                Toast.makeText(this, "Permissão negada. Os lembretes podem não funcionar.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Lembretes de Medicamentos";
            String description = "Notificações para lembrar de tomar os medicamentos";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private void scheduleNotification(String remedioId, String nome, String horario) {
        String[] partesHorario = horario.split(":");
        if (partesHorario.length != 2) {
            Log.e(TAG, "Horário inválido para agendamento: " + horario);
            return;
        }

        int hora = Integer.parseInt(partesHorario[0]);
        int minuto = Integer.parseInt(partesHorario[1]);

        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(System.currentTimeMillis());
        calendar.set(Calendar.HOUR_OF_DAY, hora);
        calendar.set(Calendar.MINUTE, minuto);
        calendar.set(Calendar.SECOND, 0);


        if (calendar.getTimeInMillis() < System.currentTimeMillis() - TimeUnit.SECONDS.toMillis(30)) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
            Toast.makeText(this, "Horário já passou hoje. Agendando para amanhã.", Toast.LENGTH_LONG).show();
        }


        Intent intent = new Intent(getApplicationContext(), NotificationPublisher.class);
        intent.putExtra("NOME_MEDICAMENTO", nome);
        intent.putExtra("HORARIO_MEDICAMENTO", horario);
        intent.putExtra("NOTIFICATION_CHANNEL_ID", CHANNEL_ID);

        int requestCode = remedioId.hashCode();
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                getApplicationContext(),
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE // FLAG_IMMUTABLE é obrigatório no Android S+
        );


        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        if (alarmManager != null) {
            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
            );
            Log.d(TAG, "Notificação agendada para: " + nome + " às " + horario);
        }
    }

    private void callExternalApiAndSave(Remedio remedioData, String remedioId) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://restcountries.com/v3.1/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        RestCountriesApi api = retrofit.create(RestCountriesApi.class);

        api.searchCountryByName(remedioData.getNome()).enqueue(new Callback<List<Country>>() {
            @Override
            public void onResponse(Call<List<Country>> call, Response<List<Country>> response) {
                String apiInfo = "";
                if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                    Country country = response.body().get(0);
                    apiInfo = " (API info: " + country.getCommonName() + " - Capital: " + country.getCapitalString() + ")";
                } else {
                    apiInfo = " (API: Sem resultados)";
                }

                Toast.makeText(MainActivity.this, "Medicamento salvo! Resultado da API: " + apiInfo, Toast.LENGTH_LONG).show();


                String finalId = (remedioId != null) ? remedioId : "TEMP_" + new Date().getTime();
                scheduleNotification(finalId, remedioData.getNome(), remedioData.getHorario());
            }

            @Override
            public void onFailure(Call<List<Country>> call, Throwable t) {
                Log.e(TAG, "Erro na chamada da API externa.", t);
                Toast.makeText(MainActivity.this, "Medicamento salvo! Erro ao chamar API externa. Notificação agendada.", Toast.LENGTH_LONG).show();

                String finalId = (remedioId != null) ? remedioId : "TEMP_" + new Date().getTime();
                scheduleNotification(finalId, remedioData.getNome(), remedioData.getHorario());
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (firestoreListener != null) {
            firestoreListener.remove();
        }
    }

    private void setupFirestoreListener() {
        firestoreListener = medicamentosRef.orderBy("horario")
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Toast.makeText(MainActivity.this, "Erro ao carregar dados.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (queryDocumentSnapshots != null) {
                        remediosNomesFormatados.clear();
                        remediosList.clear();

                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {

                            Remedio remedio = document.toObject(Remedio.class);
                            remedio.setId(document.getId());

                            remediosList.add(remedio);

                            boolean consumido = remedio.getConsumido() != null && remedio.getConsumido();
                            String status = consumido ? " [ CONSUMIDO ]" : " [ NAO CONSUMIDO ]";
                            remediosNomesFormatados.add(remedio.getNome() + " às " + remedio.getHorario() + status);
                        }
                        remedioAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void salvarOuAtualizarRemedio() {
        String nome = nomeEditText.getText().toString().trim();
        String descricao = descricaoEditText.getText().toString().trim();
        String horario = horarioEditText.getText().toString().trim();
        boolean consumido = consumidoCheckBox.isChecked();

        if (nome.isEmpty() || horario.isEmpty()) {
            Toast.makeText(this, "Nome e Horário são obrigatórios.", Toast.LENGTH_SHORT).show();
            return;
        }

        Remedio remedioData = new Remedio(consumido, descricao, horario, nome);

        if (remedioIdParaEditar != null) {
            medicamentosRef.document(remedioIdParaEditar).set(remedioData)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(MainActivity.this, "Medicamento Atualizado! Notificação reagendada.", Toast.LENGTH_SHORT).show();
                        callExternalApiAndSave(remedioData, remedioIdParaEditar);
                        limparCamposEVoltarParaModoSalvar();
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Erro ao atualizar documento", e));
        } else {
            medicamentosRef.add(remedioData)
                    .addOnSuccessListener(documentReference -> {
                        String novoRemedioId = documentReference.getId();
                        remedioData.setId(novoRemedioId);

                        Toast.makeText(MainActivity.this, "Medicamento Adicionado! Chamando API...", Toast.LENGTH_SHORT).show();
                        callExternalApiAndSave(remedioData, novoRemedioId);
                        limparCamposEVoltarParaModoSalvar();
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Erro ao adicionar documento", e));
        }
    }

    private void excluirRemedio(String remedioId) {
        medicamentosRef.document(remedioId).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Medicamento excluído!", Toast.LENGTH_SHORT).show();
                    limparCamposEVoltarParaModoSalvar();
                })
                .addOnFailureListener(e -> Log.e(TAG, "Erro ao excluir documento", e));
    }

    private void limparCamposEVoltarParaModoSalvar() {
        nomeEditText.setText("");
        descricaoEditText.setText("");
        horarioEditText.setText("");
        consumidoCheckBox.setChecked(false);

        remedioIdParaEditar = null;
        adicionarButton.setText(R.string.txt_btnAdicionar);
        nomeEditText.requestFocus();
    }
}