package com.example.contactmanager.adapter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.contactmanager.R;
import com.example.contactmanager.model.Contact;


public class ContactAdapter extends ListAdapter<Contact, ContactAdapter.ContactViewHolder> {

    private static final int[] AVATAR_COLORS = {
            0xFF6200EE, 0xFF03DAC6, 0xFFE91E63, 0xFF1976D2,
            0xFF388E3C, 0xFFF57C00, 0xFF7B1FA2, 0xFFD32F2F,
            0xFF0288D1, 0xFF00796B
    };

    private OnContactClickListener listener;
    private OnContactLongClickListener longClickListener;

    public interface OnContactClickListener {
        void onContactClick(Contact contact, View sharedView);
    }

    public interface OnContactLongClickListener {
        void onContactLongClick(Contact contact, View view);
    }

    public ContactAdapter() {
        super(DIFF_CALLBACK);
    }

    private static final DiffUtil.ItemCallback<Contact> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Contact>() {
                @Override
                public boolean areItemsTheSame(@NonNull Contact oldItem, @NonNull Contact newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Contact oldItem, @NonNull Contact newItem) {
                    return oldItem.getFullName().equals(newItem.getFullName())
                            && safeEquals(oldItem.getPhonePrimary(), newItem.getPhonePrimary())
                            && oldItem.isFavorite() == newItem.isFavorite()
                            && safeEquals(oldItem.getPhotoUri(), newItem.getPhotoUri());
                }

                private boolean safeEquals(String a, String b) {
                    if (a == null && b == null) return true;
                    if (a == null || b == null) return false;
                    return a.equals(b);
                }
            };

    public void setOnContactClickListener(OnContactClickListener listener) {
        this.listener = listener;
    }

    public void setOnContactLongClickListener(OnContactLongClickListener longClickListener) {
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact contact = getItem(position);
        holder.bind(contact);
    }

    public Contact getContactAt(int position) {
        return getItem(position);
    }

    class ContactViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imgAvatar;
        private final TextView tvName;
        private final TextView tvPhone;
        private final TextView tvCompany;
        private final ImageView imgFavorite;

        ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            imgAvatar = itemView.findViewById(R.id.img_avatar);
            tvName = itemView.findViewById(R.id.tv_contact_name);
            tvPhone = itemView.findViewById(R.id.tv_contact_phone);
            tvCompany = itemView.findViewById(R.id.tv_contact_company);
            imgFavorite = itemView.findViewById(R.id.img_favorite_indicator);

            itemView.setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onContactClick(getItem(pos), imgAvatar);
                }
            });

            itemView.setOnLongClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && longClickListener != null) {
                    longClickListener.onContactLongClick(getItem(pos), v);
                    return true;
                }
                return false;
            });
        }

        void bind(Contact contact) {
            String name = contact.getFullName();
            tvName.setText(name.isEmpty() ? "Unknown" : name);

            if (contact.getPhonePrimary() != null && !contact.getPhonePrimary().isEmpty()) {
                tvPhone.setText(contact.getPhonePrimary());
                tvPhone.setVisibility(View.VISIBLE);
            } else {
                tvPhone.setVisibility(View.GONE);
            }

            if (contact.getCompany() != null && !contact.getCompany().isEmpty()) {
                tvCompany.setText(contact.getCompany());
                tvCompany.setVisibility(View.VISIBLE);
            } else {
                tvCompany.setVisibility(View.GONE);
            }

            imgFavorite.setVisibility(contact.isFavorite() ? View.VISIBLE : View.GONE);

            // Avatar: photo or colored initials
            if (contact.getPhotoUri() != null && !contact.getPhotoUri().isEmpty()) {
                imgAvatar.setBackground(null);
                Glide.with(itemView.getContext())
                        .load(Uri.parse(contact.getPhotoUri()))
                        .circleCrop()
                        .placeholder(createInitialsDrawable(itemView.getContext(), contact))
                        .into(imgAvatar);
                imgAvatar.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
                imgAvatar.getLayoutParams().height = ViewGroup.LayoutParams.MATCH_PARENT;
            } else {
                imgAvatar.setImageDrawable(createInitialsDrawable(itemView.getContext(), contact));
            }
        }

        private android.graphics.drawable.Drawable createInitialsDrawable(Context ctx, Contact contact) {
            // Create a circular drawable with initials
            String initials = contact.getInitials();
            int color = AVATAR_COLORS[Math.abs(contact.getFullName().hashCode()) % AVATAR_COLORS.length];
            return new AvatarDrawable(initials, color);
        }
    }

    // Simple drawable for showing initials
    public static class AvatarDrawable extends android.graphics.drawable.Drawable {
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String initials;

        public AvatarDrawable(String initials, int color) {
            this.initials = initials != null ? initials : "?";
            bgPaint.setColor(color);
            bgPaint.setStyle(Paint.Style.FILL);
            textPaint.setColor(0xFFFFFFFF);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        }

        @Override
        public void draw(@NonNull android.graphics.Canvas canvas) {
            android.graphics.Rect bounds = getBounds();
            float cx = bounds.centerX();
            float cy = bounds.centerY();
            float radius = Math.min(cx, cy);

            canvas.drawCircle(cx, cy, radius, bgPaint);

            textPaint.setTextSize(radius * 0.7f);
            android.graphics.Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = cy - (fm.ascent + fm.descent) / 2;
            canvas.drawText(initials, cx, textY, textPaint);
        }

        @Override
        public void setAlpha(int alpha) { bgPaint.setAlpha(alpha); }

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {
            bgPaint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
