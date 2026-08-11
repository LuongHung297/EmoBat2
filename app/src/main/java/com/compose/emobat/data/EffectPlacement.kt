package com.compose.emobat.data

/**
 * Cách đặt lớp hiệu ứng trên màn sạc.
 *
 * Mỗi loại art được vẽ cho một vùng khác nhau: lửa/khói là dải ngang chạm mép dưới,
 * mưa/tuyết phủ kín màn, pháo giấy bung từ trên xuống. Ép tất cả về một kiểu thì
 * cái nào cũng sai tỉ lệ, nên để catalog khai rõ từng effect.
 */
enum class EffectPlacement(val id: String) {
    /** Phủ kín màn, cắt phần thừa. Hợp với hạt rải đều: mưa, tuyết, lấp lánh. */
    Full("full"),

    /** Dải ngang chạm mép dưới, cao theo tỉ lệ gốc. Lửa, khói, cỏ, sóng. */
    Bottom("bottom"),

    /** Dải ngang chạm mép trên. Pháo giấy, tia sét, mây. */
    Top("top"),

    /** Nằm giữa màn, không cắt. Vòng sáng, tia toả quanh emoji. */
    Center("center");

    companion object {
        /** Không khai hoặc khai sai thì phủ kín — an toàn nhất khi chưa biết art thế nào. */
        fun of(raw: String?): EffectPlacement =
            entries.firstOrNull { it.id == raw?.lowercase() } ?: Full
    }
}
