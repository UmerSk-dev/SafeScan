package com.safescan.android.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ReceiverProfile;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.scan.PaymentDetailsActivity;
import com.safescan.android.util.RiskUiHelper;

import java.util.ArrayList;
import java.util.List;

public class SearchResultsActivity extends AppCompatActivity {

    public static final String EXTRA_QUERY = "extra_query";

    private ProgressBar progressBar;
    private TextView tvEmptyState;
    private final List<ReceiverProfile> results = new ArrayList<>();
    private ResultsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_results);

        String query = getIntent().getStringExtra(EXTRA_QUERY);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        TextView tvHeader = findViewById(R.id.tvResultsHeader);
        tvHeader.setText("Results for \"" + query + "\"");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerResults);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ResultsAdapter();
        recycler.setAdapter(adapter);

        SafeScanRepository repository = new SafeScanRepository(this);
        repository.searchReceivers(query, 0, 30).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS && res.data != null) {
                progressBar.setVisibility(View.GONE);
                results.clear();
                if (res.data.items != null) results.addAll(res.data.items);
                adapter.notifyDataSetChanged();
                tvEmptyState.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private class ResultsAdapter extends RecyclerView.Adapter<ResultsAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_simple_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            ReceiverProfile rp = results.get(position);
            holder.tvTitle.setText(rp.displayName != null && !rp.displayName.isEmpty() ? rp.displayName : rp.upiId);
            holder.tvSubtitle.setText(rp.upiId + " • " + rp.totalReports + " reports");
            String status = rp.riskAssessment != null ? rp.riskAssessment.riskStatus : "NOT_ASSESSED";
            RiskUiHelper.applyRiskBadge(SearchResultsActivity.this, holder.tvBadge, status);
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(SearchResultsActivity.this, PaymentDetailsActivity.class);
                intent.putExtra(PaymentDetailsActivity.EXTRA_RECEIVER_PROFILE, rp);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return results.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTitle, tvSubtitle, tvBadge;

            VH(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvTitle);
                tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
                tvBadge = itemView.findViewById(R.id.tvBadge);
            }
        }
    }
}
