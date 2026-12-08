package ir.amirali.gtasamodmenu

import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Conservative GTA SA Mobile v4 save editor.
 * All edits are made in memory and returned as a NEW byte array.
 * The caller must write to a new SAF document first; never overwrite source directly.
 */
object SaveEngine {
    data class Report(val bytes: Int, val blocks: Int, val formatVersion: Int, val checksumOk: Boolean)
    data class Options(
        val money: Int? = null,
        val health: Float? = null,
        val armor: Float? = null,
        val muscle: Float? = null,       // 0..100 percent
        val fat: Float? = null,          // 0..100 percent
        val stamina: Float? = null,      // 0..1000 internal scale
        val sexAppeal: Float? = null,    // 0..1000 internal scale
        val maxWeaponSkills: Boolean = false,
        val ammo: Int? = null
    )
    private val fixed = mapOf(
        0 to 433, 6 to 19928, 7 to 5, 9 to 10005, 11 to 165,
        13 to 5, 14 to 5, 15 to 49, 16 to 1945, 17 to 6729,
        18 to 26321, 19 to 645, 21 to 264, 23 to 105, 26 to 3841,
        27 to 145, 28 to 357
    )
    private val names = mapOf(
        1 to 22, 2 to 24, 3 to 27, 4 to 29, 5 to 31, 6 to 34,
        7 to 38, 8 to 39, 9 to 41, 10 to 42, 11 to 46, 12 to 40
    )
    private fun u32(b: ByteArray, p: Int): Long =
        ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
    private fun i32(b: ByteArray, p: Int) = ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).int
    private fun f32(b: ByteArray, p: Int) = ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).float
    private fun putI(b: ByteArray, p: Int, v: Int) { ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(v) }
    private fun putF(b: ByteArray, p: Int, v: Float) { require(v.isFinite()); ByteBuffer.wrap(b, p, 4).order(ByteOrder.LITTLE_ENDIAN).putFloat(v) }
    private fun checksum(b: ByteArray): Long {
        var s=0L
        for(i in 0 until b.size-4) s=(s+(b[i].toInt() and 255)) and 0xffffffffL
        return s
    }
    private fun locate(b: ByteArray): IntArray {
        require(b.size >= 100000 && b.size % 4 == 0) { "اندازه فایل ذخیره معتبر نیست" }
        require(checksum(b) == u32(b,b.size-4)) { "Checksum فایل معتبر نیست؛ هیچ تغییری اعمال نشد" }
        val version = u32(b,5).toInt()
        require(version == 0x147728c3) { "این موتور فعلاً فقط فرمت موبایل v4 را می‌پذیرد" }
        val starts=IntArray(30)
        var pos=0
        for(n in 0 until 29) {
            require(pos+5<=b.size && String(b,pos,5,Charsets.US_ASCII)=="BLOCK") { "ساختار بلوک $n معتبر نیست" }
            starts[n]=pos
            val size=when(n) {
                5 -> 9 + 28 * u32(b,pos+5).toInt()
                else -> fixed[n] ?: run {
                    val next=findTag(b,pos+5)
                    require(next>pos) { "مرز بلوک $n پیدا نشد" }
                    next-pos
                }
            }
            require(size>=5 && pos+size<=b.size) { "طول بلوک $n نامعتبر است" }
            pos += size
        }
        starts[29]=pos
        return starts
    }
    private fun findTag(b:ByteArray, from:Int):Int {
        var i=from
        while(i<=b.size-5) {
            if(b[i]==66.toByte() && b[i+1]==76.toByte() && b[i+2]==79.toByte() && b[i+3]==67.toByte() && b[i+4]==75.toByte()) return i
            i++
        }
        return -1
    }
    fun inspect(input:ByteArray):Report {
        val starts=locate(input)
        return Report(input.size,29,4,true)
    }
    fun edit(input:ByteArray, o:Options):ByteArray {
        val starts=locate(input)
        val out=input.copyOf()
        // PlayerInfo block 15: offsets are relative to the BLOCK marker.
        val p=starts[15]
        o.money?.let { require(it>=0); putI(out,p+9,it); putI(out,p+21,it) }
        // Stats block 16 payload: 82 floats precede the integer section.
        val st=starts[16]+5
        o.stamina?.let { putF(out,st+22*4,it.coerceIn(0f,1000f)) }
        o.muscle?.let { putF(out,st+23*4,(it.coerceIn(0f,100f))*10f) }
        o.fat?.let { putF(out,st+21*4,(it.coerceIn(0f,100f))*10f) }
        o.sexAppeal?.let { putF(out,st+25*4,it.coerceIn(0f,1000f)) }
        if(o.maxWeaponSkills) for(idx in 69..79) putF(out,st+idx*4,1000f)
        // Locate 13 weapon slots by validating every weapon ID in block 2.
        val poolStart=starts[2]+5
        val poolEnd=starts[3]
        var table=-1
        var off=poolStart
        while(off+13*28<=poolEnd) {
            var valid=true; var count=0
            for(k in 0 until 13) {
                val id=i32(out,off+k*28)
                if(id !in setOf(0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,22,23,24,25,26,27,28,29,30,31,32,33,34,35,36,37,38,39,40,41,42,43,44,45,46)) valid=false
                if(id!=0) count++
            }
            if(valid && count>=5) { table=off; break }
            off+=4
        }
        require(table>=0) { "جدول اسلحه پیدا نشد؛ سیو دست‌نخورده باقی ماند" }
        o.health?.let { require(it in 0f..10000f); putF(out,table-8,it) }
        o.armor?.let { require(it in 0f..10000f); putF(out,table-4,it) }
        o.ammo?.let { ammo ->
            require(ammo in 0..1000000)
            for(k in 0 until 13) {
                val slot=table+k*28
                val id=i32(out,slot)
                if(id!=0 && id !in setOf(1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,40,43,44,45,46)) {
                    putI(out,slot+12,ammo)
                }
            }
        }
        putI(out,out.size-4,checksum(out).toInt())
        // Re-open and validate structural invariants before returning.
        locate(out)
        return out
    }
}
