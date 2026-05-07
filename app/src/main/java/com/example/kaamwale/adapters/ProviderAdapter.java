package com.example.kaamwale.adapters;

import android.location.Location;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.models.Provider;
import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.GeoPoint;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProviderAdapter extends FirestoreRecyclerAdapter<Provider, ProviderAdapter.ProviderViewHolder> {

    private static final String TAG = "ProviderAdapter";

    private OnProviderClickListener listener;
    private GeoPoint currentUserLocation;

    public interface OnProviderClickListener {
        void onProviderClick(Provider provider);
    }

    public ProviderAdapter(@NonNull FirestoreRecyclerOptions<Provider> options, GeoPoint currentUserLocation, OnProviderClickListener listener) {
        super(options);
        this.currentUserLocation = currentUserLocation;
        this.listener = listener;
    }

    @Override
    protected void onBindViewHolder(@NonNull ProviderViewHolder holder, int position, @NonNull Provider provider) {
        Log.d(TAG, "onBindViewHolder: Binding provider at position " + position + ": " + (provider != null ? provider.getName() : "null"));

        if (provider != null) {
            holder.providerName.setText(provider.getName() != null ? provider.getName() : "N/A");
            holder.providerCategory.setText(provider.getCategory() != null ? provider.getCategory() : "N/A");
            holder.providerRating.setText(String.format("%.1f", provider.getRating()));
            holder.providerPrice.setText(String.format("₹%d", provider.getPrice()));

            // Calculate distance
            if (currentUserLocation != null && provider.getLocation() != null) {
                float[] results = new float[1];
                Location.distanceBetween(
                        currentUserLocation.getLatitude(),
                        currentUserLocation.getLongitude(),
                        provider.getLocation().getLatitude(),
                        provider.getLocation().getLongitude(),
                        results
                );
                holder.providerDistance.setText(String.format("%.1f km", results[0] / 1000));
                holder.providerDistance.setVisibility(View.VISIBLE);
            } else {
                holder.providerDistance.setText("N/A");
                holder.providerDistance.setVisibility(View.VISIBLE);
            }

            holder.btnBook.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onProviderClick(provider);
                }
            });
        } else {
            Log.w(TAG, "onBindViewHolder: Provider object is null at position " + position);
            holder.clearAllFields();
        }
    }

    @NonNull
    @Override
    public ProviderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_provider, parent, false);
        return new ProviderViewHolder(view);
    }

    public static class ProviderViewHolder extends RecyclerView.ViewHolder {
        CircleImageView profileImage;
        TextView providerName, providerCategory, providerRating, providerPrice, providerDistance;
        MaterialButton btnBook;

        public ProviderViewHolder(@NonNull View itemView) {
            super(itemView);
            profileImage = itemView.findViewById(R.id.profile_image);
            providerName = itemView.findViewById(R.id.provider_name);
            providerCategory = itemView.findViewById(R.id.provider_category);
            providerRating = itemView.findViewById(R.id.provider_rating);
            providerPrice = itemView.findViewById(R.id.provider_price);
            providerDistance = itemView.findViewById(R.id.provider_distance);
            btnBook = itemView.findViewById(R.id.btnBook);
        }

        public void clearAllFields() {
            if (providerName != null) providerName.setText("");
            if (providerCategory != null) providerCategory.setText("");
            if (providerRating != null) providerRating.setText("");
            if (providerPrice != null) providerPrice.setText("");
            if (providerDistance != null) providerDistance.setText("");
        }
    }
}
