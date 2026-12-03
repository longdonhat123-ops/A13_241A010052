package vn.edu.vhu.ltdd.a13crud;

import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SinhVienAdapter.OnSuKien {

    // TODO: thay 2201234567 bằng MSSV của bạn
    private static final String TAG = "A13_241A010052";

    private SinhVienDao dao;
    private final List<SinhVien> danhSach = new ArrayList<>();
    private SinhVienAdapter adapter;

    private RecyclerView rv;
    private TextView tvTrong, tvThongKe;

    private String tuKhoa = "";
    private int kieuSapXep = SinhVienDao.SX_HO_TEN;

    /**
     * Activity Result API (đã học ở A5): đăng ký MỘT LẦN ở onCreate,
     * dùng lại cho cả thêm mới lẫn sửa. Khi màn hình Form đóng với RESULT_OK
     * thì ta nạp lại danh sách.
     */
    private final ActivityResultLauncher<android.content.Intent> moForm =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), kq -> {
                if (kq.getResultCode() == RESULT_OK) {
                    napLai();
                    Snackbar.make(rv, R.string.da_luu, Snackbar.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Template Empty Views Activity dùng theme NoActionBar, nên phải tự
        // khai báo Toolbar làm thanh hành động. Thiếu dòng này thì menu
        // (ô tìm kiếm, sắp xếp) KHÔNG hiện ra dù onCreateOptionsMenu vẫn chạy.
        setSupportActionBar(findViewById(R.id.toolbar));

        dao = new SinhVienDao(this);

        rv = findViewById(R.id.rvSinhVien);
        tvTrong = findViewById(R.id.tvTrong);
        tvThongKe = findViewById(R.id.tvThongKe);
        FloatingActionButton fab = findViewById(R.id.fabThem);

        adapter = new SinhVienAdapter(danhSach, this);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        fab.setOnClickListener(v -> moForm.launch(FormActivity.intentThemMoi(this)));

        napLai();
    }

    // ------------------------------------------------------------- menu ----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        // SearchView nằm trong thanh công cụ. Lấy ra từ MenuItem để gắn sự kiện.
        MenuItem mTim = menu.findItem(R.id.action_tim);
        SearchView sv = (SearchView) mTim.getActionView();
        if (sv != null) {
            sv.setQueryHint(getString(R.string.goi_y_tim));
            sv.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    return false;   // false = để hệ thống đóng bàn phím như bình thường
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    tuKhoa = newText;   // lọc ngay khi gõ
                    napLai();
                    return true;
                }
            });
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        // Từ AGP 8, R.id KHÔNG còn là hằng số nên không dùng switch-case được nữa.
        if (id == R.id.action_sx_ten) {
            kieuSapXep = SinhVienDao.SX_HO_TEN;
            napLai();
            return true;
        } else if (id == R.id.action_sx_diem) {
            kieuSapXep = SinhVienDao.SX_DIEM_GIAM;
            napLai();
            return true;
        } else if (id == R.id.action_sx_ma) {
            kieuSapXep = SinhVienDao.SX_MA_SV;
            napLai();
            return true;
        } else if (id == R.id.action_xoa_het) {
            hoiXoaHet();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------- sự kiện của adapter --

    @Override
    public void onBam(SinhVien sv) {
        moForm.launch(FormActivity.intentSua(this, sv));
    }

    @Override
    public void onBamGiu(SinhVien sv) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.hoi_xoa_tieu_de)
                .setMessage(getString(R.string.hoi_xoa_noi_dung, sv.getHoTen()))
                .setNegativeButton(R.string.huy, null)
                .setPositiveButton(R.string.xoa, (d, w) -> xoaCoHoanTac(sv))
                .show();
    }

    /**
     * Xóa kèm Hoàn tác.
     *
     * Hoàn tác ở đây KHÔNG phải chèn lại vào danh sách trên màn hình,
     * mà là chèn lại vào CSDL — vì dòng đã bị xóa thật. id cũ không giữ được
     * (SQLite cấp id mới), nhưng mọi dữ liệu khác thì nguyên vẹn.
     */
    private void xoaCoHoanTac(SinhVien sv) {
        int soDong = dao.xoa(sv.getId());
        Log.d(TAG, "xoa id=" + sv.getId() + " → " + soDong + " dòng");
        napLai();

        Snackbar.make(rv, getString(R.string.da_xoa, sv.getHoTen()), Snackbar.LENGTH_LONG)
                .setAction(R.string.hoan_tac, v -> {
                    SinhVien lai = new SinhVien(sv.getMaSv(), sv.getHoTen(),
                            sv.getLop(), sv.getDiem(), sv.getEmail());
                    dao.themMoi(lai);
                    napLai();
                })
                .show();
    }

    private void hoiXoaHet() {
        if (danhSach.isEmpty()) {
            Snackbar.make(rv, R.string.khong_co_gi_de_xoa, Snackbar.LENGTH_SHORT).show();
            return;
        }
        final int soLuong = danhSach.size();
        new AlertDialog.Builder(this)
                .setTitle(R.string.hoi_xoa_het_tieu_de)
                .setMessage(getString(R.string.hoi_xoa_het_noi_dung, soLuong))
                .setNegativeButton(R.string.huy, null)
                .setPositiveButton(R.string.xoa_het_nut, (d, w) -> {
                    List<Long> ids = new ArrayList<>();
                    for (SinhVien sv : danhSach) ids.add(sv.getId());
                    int n = dao.xoaNhieu(ids);          // một giao dịch duy nhất
                    napLai();
                    Snackbar.make(rv, getString(R.string.da_xoa_n, n), Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }

    // ----------------------------------------------------------- nạp lại ---

    /** Đọc lại từ CSDL theo từ khóa + kiểu sắp xếp hiện tại, rồi vẽ lại màn hình. */
    private void napLai() {
        List<SinhVien> moi = dao.danhSach(tuKhoa, kieuSapXep);
        danhSach.clear();
        danhSach.addAll(moi);
        adapter.notifyDataSetChanged();

        boolean trong = danhSach.isEmpty();
        tvTrong.setVisibility(trong ? View.VISIBLE : View.GONE);
        rv.setVisibility(trong ? View.GONE : View.VISIBLE);
        tvTrong.setText(tuKhoa.isEmpty() ? R.string.chua_co_du_lieu : R.string.khong_tim_thay);

        tvThongKe.setText(String.format(Locale.US, "%s: %d  ·  %s: %.2f",
                getString(R.string.tong_so), dao.dem(),
                getString(R.string.diem_tb), dao.diemTrungBinh()));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        dao.dong();
    }
}
