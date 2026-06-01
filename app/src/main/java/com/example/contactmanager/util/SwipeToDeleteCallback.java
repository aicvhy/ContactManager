package com.example.contactmanager.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.contactmanager.R;

public abstract class SwipeToDeleteCallback extends ItemTouchHelper.SimpleCallback {

    private final Drawable deleteIcon;
    private final int intrinsicWidth;
    private final int intrinsicHeight;
    private final ColorDrawable background;
    private final int backgroundColor;
    private final Paint textPaint;

    protected SwipeToDeleteCallback(Context context) {
        super(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT);
        deleteIcon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_delete);
        intrinsicWidth = deleteIcon != null ? deleteIcon.getIntrinsicWidth() : 48;
        intrinsicHeight = deleteIcon != null ? deleteIcon.getIntrinsicHeight() : 48;
        background = new ColorDrawable();
        backgroundColor = Color.parseColor("#F44336");
        textPaint = new Paint();
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(45);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setAntiAlias(true);
    }

    @Override
    public boolean onMove(@NonNull RecyclerView rv,
                          @NonNull RecyclerView.ViewHolder vh,
                          @NonNull RecyclerView.ViewHolder target) {
        return false;
    }

    @Override
    public void onChildDraw(@NonNull Canvas c,
                            @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder,
                            float dX, float dY,
                            int actionState, boolean isCurrentlyActive) {

        RecyclerView.ViewHolder vh = viewHolder;
        android.view.View itemView = vh.itemView;
        int itemHeight = itemView.getBottom() - itemView.getTop();
        boolean isCancelled = dX == 0 && !isCurrentlyActive;

        if (isCancelled) {
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, false);
            return;
        }

        background.setColor(backgroundColor);

        if (dX < 0) {
            // Swipe left
            background.setBounds(
                    itemView.getRight() + (int) dX,
                    itemView.getTop(),
                    itemView.getRight(),
                    itemView.getBottom()
            );
        } else {
            // Swipe right
            background.setBounds(
                    itemView.getLeft(),
                    itemView.getTop(),
                    itemView.getLeft() + (int) dX,
                    itemView.getBottom()
            );
        }
        background.draw(c);

        // Draw delete icon
        int iconTop = itemView.getTop() + (itemHeight - intrinsicHeight) / 2;
        int iconBottom = iconTop + intrinsicHeight;

        if (dX < 0) {
            // Swipe left - icon on the right side
            int iconLeft = itemView.getRight() - 72 - intrinsicWidth;
            int iconRight = itemView.getRight() - 72;
            if (deleteIcon != null) {
                deleteIcon.setTint(Color.WHITE);
                deleteIcon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                deleteIcon.draw(c);
            }
        } else {
            // Swipe right - icon on the left side
            int iconLeft = itemView.getLeft() + 72;
            int iconRight = iconLeft + intrinsicWidth;
            if (deleteIcon != null) {
                deleteIcon.setTint(Color.WHITE);
                deleteIcon.setBounds(iconLeft, iconTop, iconRight, iconBottom);
                deleteIcon.draw(c);
            }
        }

        super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
    }
}
