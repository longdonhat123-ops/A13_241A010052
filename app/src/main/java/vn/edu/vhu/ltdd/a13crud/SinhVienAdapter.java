package vn.edu.vhu.ltdd.a13crud;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Adapter RecyclerView — giữ nguyên mẫu của A10/A12, chỉ thêm hai sự kiện:
 * bấm (sửa) và bấm giữ (xóa). Adapter KHÔNG tự mở màn hình hay hiện hộp thoại;
 * nó chỉ báo ra ngoài qua interface, để Activity quyết định.
 */
public class SinhVienAdapter extends RecyclerView.Adapter<SinhVienAdapter.SvViewHolder> {

    public interface OnSuKien {
        void onBam(SinhVien sv);
        void onBamGiu(SinhVien sv);
    }

    static class SvViewHolder extends RecyclerView.ViewHolder {
        final TextView tvHoTen, tvMaLop, tvDiem, tvEmail;

        SvViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHoTen = itemView.findViewById(R.id.tvHoTen);
            tvMaLop = itemView.findViewById(R.id.tvMaLop);
            tvDiem = itemView.findViewById(R.id.tvDiem);
            tvEmail = itemView.findViewById(R.id.tvEmail);
        }
    }

    private final List<SinhVien> danhSach;
    private final OnSuKien suKien;

    public SinhVienAdapter(List<SinhVien> danhSach, OnSuKien suKien) {
        this.danhSach = danhSach;
        this.suKien = suKien;
    }

    @NonNull
    @Override
    public SvViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_sinh_vien, parent, false);
        return new SvViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SvViewHolder holder, int position) {
        SinhVien sv = danhSach.get(position);
        holder.tvHoTen.setText(sv.getHoTen());
        holder.tvMaLop.setText(sv.getMaSv() + " · " + sv.getLop());
        holder.tvDiem.setText(sv.diemHienThi());

        // Email có thể null — ẩn hẳn dòng đó thay vì hiện chữ "null"
        if (sv.getEmail() == null || sv.getEmail().trim().isEmpty()) {
            holder.tvEmail.setVisibility(View.GONE);
        } else {
            holder.tvEmail.setVisibility(View.VISIBLE);
            holder.tvEmail.setText(sv.getEmail());
        }

        holder.itemView.setOnClickListener(v -> {
            // Lấy vị trí TẠI THỜI ĐIỂM BẤM, không dùng biến position của onBind:
            // danh sách có thể đã đổi sau khi bind.
            int vt = holder.getBindingAdapterPosition();
            if (vt != RecyclerView.NO_POSITION && suKien != null) {
                suKien.onBam(danhSach.get(vt));
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            int vt = holder.getBindingAdapterPosition();
            if (vt != RecyclerView.NO_POSITION && suKien != null) {
                suKien.onBamGiu(danhSach.get(vt));
                return true;    // true = đã xử lý, đừng gọi tiếp onClick
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return danhSach.size();
    }
}
