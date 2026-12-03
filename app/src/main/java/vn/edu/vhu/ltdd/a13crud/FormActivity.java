package vn.edu.vhu.ltdd.a13crud;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * MỘT màn hình dùng cho CẢ hai việc: thêm mới và sửa.
 *
 * Phân biệt bằng dữ liệu nhận qua Intent:
 *   - không có EXTRA_SINH_VIEN  → đang thêm mới
 *   - có EXTRA_SINH_VIEN        → đang sửa dòng đó
 *
 * Viết hai Activity gần giống nhau là cách chắc chắn để sau này sửa sót một bên.
 */
public class FormActivity extends AppCompatActivity {

    public static final String EXTRA_SINH_VIEN = "extra_sinh_vien";

    /** Hàm tiện ích để màn hình gọi không phải nhớ tên khóa Intent. */
    public static Intent intentThemMoi(Context ctx) {
        return new Intent(ctx, FormActivity.class);
    }

    public static Intent intentSua(Context ctx, SinhVien sv) {
        Intent i = new Intent(ctx, FormActivity.class);
        i.putExtra(EXTRA_SINH_VIEN, sv);
        return i;
    }

    private SinhVienDao dao;
    private SinhVien dangSua;          // null = thêm mới

    private EditText edtMaSv, edtHoTen, edtLop, edtDiem, edtEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_form);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.form_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        dao = new SinhVienDao(this);

        edtMaSv = findViewById(R.id.edtMaSv);
        edtHoTen = findViewById(R.id.edtHoTen);
        edtLop = findViewById(R.id.edtLop);
        edtDiem = findViewById(R.id.edtDiem);
        edtEmail = findViewById(R.id.edtEmail);
        TextView tvTieuDe = findViewById(R.id.tvTieuDe);
        Button btnLuu = findViewById(R.id.btnLuu);
        Button btnHuy = findViewById(R.id.btnHuy);

        // getSerializableExtra(String) bị đánh dấu lỗi thời từ API 33, nhưng bản
        // hai tham số lại chỉ có từ API 33. minSdk của môn là 24 nên ta dùng bản cũ.
        Object nhan = getIntent().getSerializableExtra(EXTRA_SINH_VIEN);
        if (nhan instanceof SinhVien) {
            dangSua = (SinhVien) nhan;
            tvTieuDe.setText(R.string.tieu_de_sua);
            btnLuu.setText(R.string.nut_cap_nhat);
            dienLenMan(dangSua);
        } else {
            tvTieuDe.setText(R.string.tieu_de_them);
            btnLuu.setText(R.string.nut_them);
        }

        btnLuu.setOnClickListener(v -> luu());
        btnHuy.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }

    private void dienLenMan(SinhVien sv) {
        edtMaSv.setText(sv.getMaSv());
        edtHoTen.setText(sv.getHoTen());
        edtLop.setText(sv.getLop());
        edtDiem.setText(sv.diemHienThi());
        edtEmail.setText(sv.getEmail() == null ? "" : sv.getEmail());
    }

    /**
     * Kiểm tra dữ liệu rồi ghi xuống CSDL.
     *
     * Mọi lỗi đều báo bằng setError ngay trên ô nhập sai và đặt con trỏ vào đó,
     * thay vì Toast chung chung "dữ liệu không hợp lệ".
     */
    private void luu() {
        String maSv = edtMaSv.getText().toString().trim();
        String hoTen = edtHoTen.getText().toString().trim();
        String lop = edtLop.getText().toString().trim();
        String sDiem = edtDiem.getText().toString().trim();
        String email = edtEmail.getText().toString().trim();

        if (maSv.isEmpty()) { baoLoi(edtMaSv, getString(R.string.loi_ma_trong)); return; }
        if (hoTen.isEmpty()) { baoLoi(edtHoTen, getString(R.string.loi_ten_trong)); return; }

        double diem;
        if (sDiem.isEmpty()) {
            diem = 0;
        } else {
            try {
                diem = Double.parseDouble(sDiem.replace(',', '.'));
            } catch (NumberFormatException e) {
                baoLoi(edtDiem, getString(R.string.loi_diem_khong_phai_so));
                return;
            }
        }
        if (diem < 0 || diem > 10) {
            baoLoi(edtDiem, getString(R.string.loi_diem_ngoai_khoang));
            return;
        }
        if (!email.isEmpty() && !email.contains("@")) {
            baoLoi(edtEmail, getString(R.string.loi_email));
            return;
        }

        long idHienTai = (dangSua == null) ? -1 : dangSua.getId();

        // Kiểm tra trùng mã TRƯỚC khi ghi, để báo lỗi ngay trên ô nhập.
        // (Ràng buộc UNIQUE trong CSDL vẫn là lớp chặn cuối cùng.)
        if (dao.trungMaSv(maSv, idHienTai)) {
            baoLoi(edtMaSv, getString(R.string.loi_ma_trung));
            return;
        }

        String emailLuu = email.isEmpty() ? null : email;

        if (dangSua == null) {
            SinhVien moi = new SinhVien(maSv, hoTen, lop, diem, emailLuu);
            long id = dao.themMoi(moi);
            if (id == -1) {
                baoLoi(edtMaSv, getString(R.string.loi_ma_trung));
                return;
            }
        } else {
            dangSua.setMaSv(maSv);
            dangSua.setHoTen(hoTen);
            dangSua.setLop(lop);
            dangSua.setDiem(diem);
            dangSua.setEmail(emailLuu);
            int soDong = dao.capNhat(dangSua);
            if (soDong == 0) {
                // Không có dòng nào khớp id — bản ghi đã bị xóa ở nơi khác.
                baoLoi(edtMaSv, getString(R.string.loi_khong_con));
                return;
            }
        }

        setResult(RESULT_OK);
        finish();
    }

    private void baoLoi(EditText o, String thongBao) {
        o.setError(thongBao);
        o.requestFocus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dao.dong();
    }
}
