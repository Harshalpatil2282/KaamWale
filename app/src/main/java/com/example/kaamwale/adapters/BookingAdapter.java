package com.example.kaamwale.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.kaamwale.R;
import com.example.kaamwale.models.Booking;
import com.example.kaamwale.models.User;
import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class BookingAdapter extends FirestoreRecyclerAdapter<Booking, BookingAdapter.BookingViewHolder> {

    public interface OnBookingActionListener {
        void onAcceptBooking(Booking booking);
        void onRejectBooking(Booking booking);
        void onCompleteBooking(Booking booking); // NEW: Complete booking action
        void onRateBooking(Booking booking);
    }

    private OnBookingActionListener listener;
    private boolean isProviderView;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    public BookingAdapter(@NonNull FirestoreRecyclerOptions<Booking> options, boolean isProviderView, OnBookingActionListener listener) {
        super(options);
        this.isProviderView = isProviderView;
        this.listener = listener;
        this.mAuth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
    }

    @Override
    protected void onBindViewHolder(@NonNull BookingViewHolder holder, int position, @NonNull Booking model) {
        // Fetch partner name
        String partnerUid = isProviderView ? model.getCustomerId() : model.getProviderId();
        db.collection("users").document(partnerUid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        User partner = documentSnapshot.toObject(User.class);
                        if (partner != null) {
                            holder.tvBookingPartnerName.setText(isProviderView ? "Customer: " + partner.getName() : "Provider: " + partner.getName());
                        }
                    } else {
                        holder.tvBookingPartnerName.setText(isProviderView ? "Customer: Unknown" : "Provider: Unknown");
                    }
                })
                .addOnFailureListener(e -> {
                    holder.tvBookingPartnerName.setText(isProviderView ? "Customer: Error" : "Provider: Error");
                });

        holder.tvBookingServiceType.setText("Service: " + model.getProviderCategory());
        holder.tvBookingDateTime.setText("Date & Time: " + model.getBookingDate() + " at " + model.getBookingTime());

        // Status with color coding
        String status = model.getStatus();
        String statusText = status.substring(0, 1).toUpperCase() + status.substring(1);
        holder.tvBookingStatus.setText("Status: " + statusText);

        // Set status color
        int statusColor;
        switch (status) {
            case "pending":
                statusColor = 0xFFFFA500; // Orange
                break;
            case "accepted":
            case "confirmed":
                statusColor = 0xFF4CAF50; // Green
                break;
            case "completed":
                statusColor = 0xFF2196F3; // Blue
                break;
            case "rejected":
                statusColor = 0xFFF44336; // Red
                break;
            default:
                statusColor = 0xFF666666; // Gray
        }
        holder.tvBookingStatus.setTextColor(statusColor);

        // Clear existing buttons
        holder.llBookingActions.removeAllViews();

        // PROVIDER VIEW: Accept/Reject pending bookings
        if (isProviderView) {
            if ("pending".equals(status)) {
                // Accept Button
                MaterialButton btnAccept = createButton(holder, "Accept", 0xFF4CAF50);
                btnAccept.setOnClickListener(v -> {
                    if (listener != null) listener.onAcceptBooking(model);
                });
                holder.llBookingActions.addView(btnAccept);

                // Reject Button
                MaterialButton btnReject = createButton(holder, "Reject", 0xFFF44336);
                btnReject.setOnClickListener(v -> {
                    if (listener != null) listener.onRejectBooking(model);
                });
                holder.llBookingActions.addView(btnReject);
            }
        }
        // CUSTOMER VIEW: Mark as completed or rate
        else {
            if ("accepted".equals(status) || "confirmed".equals(status)) {
                // Mark as Completed Button (for customer)
                MaterialButton btnComplete = createButton(holder, "Mark as Completed", 0xFF2196F3);
                btnComplete.setOnClickListener(v -> {
                    if (listener != null) listener.onCompleteBooking(model);
                });
                holder.llBookingActions.addView(btnComplete);
            } else if ("completed".equals(status) && !model.isRated()) {
                // Rate Button
                MaterialButton btnRate = createButton(holder, "Rate Service", 0xFFFF6B35);
                btnRate.setOnClickListener(v -> {
                    if (listener != null) listener.onRateBooking(model);
                });
                holder.llBookingActions.addView(btnRate);
            } else if ("completed".equals(status) && model.isRated()) {
                // Show rated status
                TextView tvRated = new TextView(holder.itemView.getContext());
                tvRated.setText("✓ Rated (" + String.format("%.1f", model.getRating()) + "★)");
                tvRated.setTextColor(0xFF4CAF50);
                tvRated.setTextSize(14);
                holder.llBookingActions.addView(tvRated);
            }
        }
    }

    // Helper method to create styled buttons
    private MaterialButton createButton(BookingViewHolder holder, String text, int backgroundColor) {
        MaterialButton button = new MaterialButton(holder.itemView.getContext());
        button.setText(text);
        button.setBackgroundColor(backgroundColor);
        button.setTextColor(0xFFFFFFFF); // White text

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMarginEnd(16);
        button.setLayoutParams(params);

        return button;
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_booking, parent, false);
        return new BookingViewHolder(view);
    }

    public static class BookingViewHolder extends RecyclerView.ViewHolder {
        TextView tvBookingPartnerName, tvBookingServiceType, tvBookingDateTime, tvBookingStatus;
        LinearLayout llBookingActions;

        public BookingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBookingPartnerName = itemView.findViewById(R.id.tvBookingPartnerName);
            tvBookingServiceType = itemView.findViewById(R.id.tvBookingServiceType);
            tvBookingDateTime = itemView.findViewById(R.id.tvBookingDateTime);
            tvBookingStatus = itemView.findViewById(R.id.tvBookingStatus);
            llBookingActions = itemView.findViewById(R.id.llBookingActions);
        }
    }
}