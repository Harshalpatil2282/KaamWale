package com.example.kaamwale.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.models.Provider;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.GeoPoint;

import java.util.List;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProviderListAdapter extends RecyclerView.Adapter<ProviderListAdapter.ProviderViewHolder> {

    private List<Provider> providerList;
    private OnProviderClickListener listener;
    private GeoPoint currentUserLocation;

    public interface OnProviderClickListener {
        void onProviderClick(Provider provider);
    }

    public ProviderListAdapter(List<Provider> providerList, GeoPoint currentUserLocation, OnProviderClickListener listener) {
        this.providerList = providerList;
        this.currentUserLocation = currentUserLocation;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ProviderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_provider, parent, false);
        return new ProviderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProviderViewHolder holder, int position) {
        Provider provider = providerList.get(position);

        holder.providerName.setText(provider.getName());
        holder.providerCategory.setText(provider.getCategory());
        holder.providerRating.setText(String.format("%.1f", provider.getRating()));
        holder.providerPrice.setText(String.format("₹%d", provider.getPrice()));

        // Display distance
        if (provider.getDistance() != null) {
            holder.providerDistance.setText(String.format("%.1f km", provider.getDistance() / 1000));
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
    }

    @Override
    public int getItemCount() {
        return providerList.size();
    }

    public void updateList(List<Provider> newList) {
        this.providerList = newList;
        notifyDataSetChanged();
    }

    static class ProviderViewHolder extends RecyclerView.ViewHolder {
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
    }
}