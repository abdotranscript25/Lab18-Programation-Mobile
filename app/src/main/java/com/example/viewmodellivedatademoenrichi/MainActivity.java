package com.example.viewmodellivedatademoenrichi;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

public class MainActivity extends AppCompatActivity {

    private CounterViewModel viewModel;
    private TextView tvCount;
    private Button btnIncrement;
    private Button btnDecrement;
    private Button btnReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCount = findViewById(R.id.tvCount);
        btnIncrement = findViewById(R.id.btnIncrement);
        btnDecrement = findViewById(R.id.btnDecrement);
        btnReset = findViewById(R.id.btnReset);

        // ✅ 1. Récupération du ViewModel (créé ou récupéré)
        //    ViewModelProvider lie le ViewModel au Lifecycle de l'Activity
        viewModel = new ViewModelProvider(this).get(CounterViewModel.class);

        // ✅ 2. Observation du LiveData (lifecycle-aware)
        //    L'observer n'est appelé QUE si l'Activity est active (STARTED/RESUMED)
        viewModel.getCount().observe(this, new Observer<Integer>() {
            @Override
            public void onChanged(Integer newCount) {
                // Mise à jour automatique de l'UI !
                tvCount.setText(String.valueOf(newCount));
                Toast.makeText(MainActivity.this, "LiveData → Count = " + newCount, Toast.LENGTH_SHORT).show();
            }
        });

        // ✅ 3. Les boutons appellent uniquement le ViewModel
        btnIncrement.setOnClickListener(v -> viewModel.increment());
        btnDecrement.setOnClickListener(v -> viewModel.decrement());
        btnReset.setOnClickListener(v -> viewModel.reset());
    }
}