package vn.edu.vhu.ltdd.a13crud;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * DAO đầy đủ bốn tác vụ CRUD + tìm kiếm + sắp xếp.
 *
 * Quy tắc xuyên suốt lớp này:
 *   - Không bao giờ nối giá trị do người dùng gõ vào câu SQL bằng dấu +.
 *     Giá trị luôn đi qua ContentValues hoặc qua dấu ? (selectionArgs).
 *   - Tên cột dùng để ORDER BY thì KHÔNG thể đặt vào dấu ?, nên phải
 *     lọc qua danh sách trắng (xem hàm cotSapXep).
 */
public class SinhVienDao {

    /** Các kiểu sắp xếp mà màn hình cho phép chọn. */
    public static final int SX_HO_TEN = 0;
    public static final int SX_DIEM_GIAM = 1;
    public static final int SX_MA_SV = 2;

    private final DbHelper helper;

    public SinhVienDao(Context context) {
        this.helper = new DbHelper(context.getApplicationContext());
    }

    // ---------------------------------------------------------------- CREATE

    /**
     * Thêm một sinh viên.
     * @return id SQLite vừa cấp, hoặc -1 nếu vi phạm ràng buộc (trùng ma_sv).
     */
    public long themMoi(SinhVien sv) {
        SQLiteDatabase db = helper.getWritableDatabase();
        long id = db.insert(DbHelper.TABLE, null, toContentValues(sv));
        if (id != -1) sv.setId(id);
        return id;
    }

    // ------------------------------------------------------------------ READ

    /**
     * Danh sách có lọc theo từ khóa và sắp xếp.
     *
     * @param tuKhoa  null hoặc rỗng = lấy hết; nếu có thì tìm trong họ tên, mã SV và lớp
     * @param kieuSapXep một trong các hằng SX_*
     */
    public List<SinhVien> danhSach(String tuKhoa, int kieuSapXep) {
        SQLiteDatabase db = helper.getReadableDatabase();

        String dieuKien = null;
        String[] thamSo = null;

        if (!TextUtils.isEmpty(tuKhoa)) {
            // LIKE '%abc%' — dấu % là ký tự đại diện của SQL.
            // Chuỗi '%' + tuKhoa + '%' nằm trong THAM SỐ, không nằm trong câu lệnh,
            // nên người dùng gõ dấu nháy đơn cũng không phá được câu SQL.
            dieuKien = DbHelper.COL_HO_TEN + " LIKE ? OR "
                    + DbHelper.COL_MA_SV + " LIKE ? OR "
                    + DbHelper.COL_LOP + " LIKE ?";
            String mau = "%" + tuKhoa.trim() + "%";
            thamSo = new String[]{mau, mau, mau};
        }

        Cursor c = db.query(DbHelper.TABLE, null, dieuKien, thamSo,
                null, null, cotSapXep(kieuSapXep));
        try {
            return docTatCa(c);
        } finally {
            c.close();
        }
    }

    /** Lấy đúng một sinh viên theo id; trả về null nếu không có. */
    public SinhVien layTheoId(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DbHelper.TABLE, null,
                DbHelper.COL_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null);
        try {
            List<SinhVien> ds = docTatCa(c);
            return ds.isEmpty() ? null : ds.get(0);
        } finally {
            c.close();
        }
    }

    /** true nếu mã sinh viên đã tồn tại ở một dòng KHÁC dòng đang sửa. */
    public boolean trungMaSv(String maSv, long idDangSua) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.query(DbHelper.TABLE, new String[]{DbHelper.COL_ID},
                DbHelper.COL_MA_SV + " = ? AND " + DbHelper.COL_ID + " <> ?",
                new String[]{maSv, String.valueOf(idDangSua)},
                null, null, null);
        try {
            return c.getCount() > 0;
        } finally {
            c.close();
        }
    }

    public int dem() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + DbHelper.TABLE, null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    public double diemTrungBinh() {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT AVG(" + DbHelper.COL_DIEM + ") FROM " + DbHelper.TABLE, null);
        try {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        } finally {
            c.close();
        }
    }

    // ---------------------------------------------------------------- UPDATE

    /**
     * Cập nhật theo id.
     * @return số dòng bị ảnh hưởng. 0 nghĩa là KHÔNG có dòng nào khớp id —
     *         thường là dấu hiệu bạn quên gán id cho đối tượng.
     */
    public int capNhat(SinhVien sv) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.update(DbHelper.TABLE, toContentValues(sv),
                DbHelper.COL_ID + " = ?", new String[]{String.valueOf(sv.getId())});
    }

    // ---------------------------------------------------------------- DELETE

    /** @return số dòng đã xóa (0 hoặc 1). */
    public int xoa(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(DbHelper.TABLE, DbHelper.COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    /**
     * Xóa nhiều dòng trong MỘT giao dịch.
     *
     * Không có giao dịch, 50 lần delete là 50 lần ghi xuống ổ đĩa — chậm thấy rõ.
     * Có giao dịch, SQLite ghi một lần duy nhất ở setTransactionSuccessful + endTransaction.
     * Nếu giữa chừng có lỗi, toàn bộ bị hủy — không có chuyện xóa được nửa chừng.
     */
    public int xoaNhieu(List<Long> dsId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        int tong = 0;
        db.beginTransaction();
        try {
            for (Long id : dsId) {
                tong += db.delete(DbHelper.TABLE, DbHelper.COL_ID + " = ?",
                        new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();   // KHÔNG gọi dòng này = hủy toàn bộ
        } finally {
            db.endTransaction();
        }
        return tong;
    }

    public void dong() {
        helper.close();
    }

    // ------------------------------------------------------------- nội bộ ---

    private ContentValues toContentValues(SinhVien sv) {
        ContentValues v = new ContentValues();
        v.put(DbHelper.COL_MA_SV, sv.getMaSv());
        v.put(DbHelper.COL_HO_TEN, sv.getHoTen());
        v.put(DbHelper.COL_LOP, sv.getLop());
        v.put(DbHelper.COL_DIEM, sv.getDiem());
        v.put(DbHelper.COL_EMAIL, sv.getEmail());   // null cũng hợp lệ
        return v;
    }

    /**
     * Danh sách trắng cho ORDER BY.
     *
     * Dấu ? của SQLite chỉ thay được GIÁ TRỊ, không thay được TÊN CỘT.
     * Vì vậy tên cột phải do chính ta quyết định, không bao giờ lấy
     * thẳng chuỗi người dùng gõ vào — nếu không là mở cửa cho SQL injection.
     */
    private String cotSapXep(int kieu) {
        switch (kieu) {
            case SX_DIEM_GIAM: return DbHelper.COL_DIEM + " DESC";
            case SX_MA_SV:     return DbHelper.COL_MA_SV + " ASC";
            case SX_HO_TEN:
            default:           return DbHelper.COL_HO_TEN + " COLLATE NOCASE ASC";
        }
    }

    private List<SinhVien> docTatCa(Cursor c) {
        List<SinhVien> ds = new ArrayList<>();
        int iId = c.getColumnIndexOrThrow(DbHelper.COL_ID);
        int iMa = c.getColumnIndexOrThrow(DbHelper.COL_MA_SV);
        int iTen = c.getColumnIndexOrThrow(DbHelper.COL_HO_TEN);
        int iLop = c.getColumnIndexOrThrow(DbHelper.COL_LOP);
        int iDiem = c.getColumnIndexOrThrow(DbHelper.COL_DIEM);
        int iMail = c.getColumnIndexOrThrow(DbHelper.COL_EMAIL);
        while (c.moveToNext()) {
            ds.add(new SinhVien(
                    c.getLong(iId),
                    c.getString(iMa),
                    c.getString(iTen),
                    c.getString(iLop),
                    c.getDouble(iDiem),
                    c.isNull(iMail) ? null : c.getString(iMail)));
        }
        return ds;
    }
}
