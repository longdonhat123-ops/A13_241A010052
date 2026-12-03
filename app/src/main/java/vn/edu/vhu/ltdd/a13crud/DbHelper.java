package vn.edu.vhu.ltdd.a13crud;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import androidx.annotation.Nullable;

/**
 * Tiếp nối DbHelper của Lab A12.
 *
 * Khác biệt quan trọng của A13:
 *   - DB_VERSION tăng từ 1 lên 2 vì ta thêm một cột mới (email).
 *   - onUpgrade KHÔNG xóa bảng nữa mà dùng ALTER TABLE để giữ nguyên dữ liệu cũ.
 *     Đây mới là cách làm thật: người dùng cập nhật app không được phép mất dữ liệu.
 */
public class DbHelper extends SQLiteOpenHelper {

    // TODO: thay 2201234567 bằng MSSV của bạn
    private static final String TAG = "A13_241A010052";

    public static final String DB_NAME = "quanlysv.db";
    public static final int DB_VERSION = 2;   // A12 là 1 → A13 là 2

    public static final String TABLE = "sinh_vien";
    public static final String COL_ID = "id";
    public static final String COL_MA_SV = "ma_sv";
    public static final String COL_HO_TEN = "ho_ten";
    public static final String COL_LOP = "lop";
    public static final String COL_DIEM = "diem";
    public static final String COL_EMAIL = "email";   // cột MỚI của A13

    private static final String SQL_CREATE =
            "CREATE TABLE " + TABLE + " (" +
                    COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COL_MA_SV + " TEXT NOT NULL UNIQUE, " +
                    COL_HO_TEN + " TEXT NOT NULL, " +
                    COL_LOP + " TEXT, " +
                    COL_DIEM + " REAL DEFAULT 0, " +
                    COL_EMAIL + " TEXT)";

    public DbHelper(@Nullable Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /** Chỉ chạy khi máy CHƯA có tệp .db — tức là người cài app lần đầu. */
    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d(TAG, "onCreate: tạo bảng " + TABLE + " (bản " + DB_VERSION + ")");
        db.execSQL(SQL_CREATE);
        themDuLieuMau(db);
    }

    /**
     * Chạy khi máy ĐÃ có tệp .db bản cũ và DB_VERSION vừa tăng.
     *
     * Viết dạng nhiều bậc thang (không có break) để một máy đang ở bản 1
     * sẽ chạy lần lượt tất cả các bước nâng cấp cho tới bản mới nhất.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "onUpgrade " + oldVersion + " → " + newVersion);
        if (oldVersion < 2) {
            // ALTER TABLE ... ADD COLUMN là lệnh duy nhất SQLite hỗ trợ tốt.
            // Cột thêm vào phải cho phép NULL hoặc có DEFAULT, vì các dòng cũ
            // không có giá trị cho nó.
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN " + COL_EMAIL + " TEXT");
        }
        // if (oldVersion < 3) { ... } — các bản sau thêm vào đây
    }

    /**
     * Phòng khi người dùng CÀI BẢN CŨ đè lên bản mới (hiếm, nhưng Android vẫn gọi).
     * Không có hàm này, app sẽ ném SQLiteException và crash.
     */
    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.w(TAG, "onDowngrade " + oldVersion + " → " + newVersion + ": tạo lại từ đầu");
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    private void themDuLieuMau(SQLiteDatabase db) {
        db.execSQL("INSERT INTO " + TABLE + " (" + COL_MA_SV + ", " + COL_HO_TEN
                + ", " + COL_LOP + ", " + COL_DIEM + ", " + COL_EMAIL + ") VALUES "
                + "('2201234567', 'Nguyễn Văn A', 'CNTT K22', 8.5, 'a.nv@vhu.edu.vn'), "
                + "('2201234568', 'Trần Thị B', 'CNTT K22', 7.0, 'b.tt@vhu.edu.vn'), "
                + "('2201234569', 'Lê Văn C', 'CNTT K23', 9.2, null)");
    }
}
