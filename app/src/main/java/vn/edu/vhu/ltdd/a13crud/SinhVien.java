package vn.edu.vhu.ltdd.a13crud;

import java.io.Serializable;

/**
 * Một dòng trong bảng sinh_vien.
 *
 * Cài Serializable để truyền cả đối tượng qua Intent sang màn hình Sửa.
 * (Lab A5 đã học Parcelable — Serializable viết nhanh hơn, phù hợp
 * với đối tượng nhỏ như thế này.)
 */
public class SinhVien implements Serializable {

    private long id;              // -1 nghĩa là "chưa có trong CSDL"
    private String maSv;
    private String hoTen;
    private String lop;
    private double diem;
    private String email;         // có thể null

    public SinhVien(long id, String maSv, String hoTen, String lop, double diem, String email) {
        this.id = id;
        this.maSv = maSv;
        this.hoTen = hoTen;
        this.lop = lop;
        this.diem = diem;
        this.email = email;
    }

    /** Dùng khi tạo mới: chưa có id vì SQLite sẽ cấp. */
    public SinhVien(String maSv, String hoTen, String lop, double diem, String email) {
        this(-1, maSv, hoTen, lop, diem, email);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getMaSv() { return maSv; }
    public void setMaSv(String maSv) { this.maSv = maSv; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }

    public String getLop() { return lop; }
    public void setLop(String lop) { this.lop = lop; }

    public double getDiem() { return diem; }
    public void setDiem(double diem) { this.diem = diem; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    /** true khi đối tượng chưa từng được lưu xuống CSDL. */
    public boolean laMoi() { return id <= 0; }

    /** 8.5 → "8.5" , 8.0 → "8.0" ; luôn một chữ số thập phân cho đều cột. */
    public String diemHienThi() {
        return String.format(java.util.Locale.US, "%.1f", diem);
    }
}
