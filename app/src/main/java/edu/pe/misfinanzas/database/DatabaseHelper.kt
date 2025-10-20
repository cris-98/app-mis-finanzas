package edu.pe.misfinanzas.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import edu.pe.misfinanzas.models.Gasto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    private val db: SQLiteDatabase by lazy { writableDatabase }

    private val _gastosFlow = MutableStateFlow<List<Gasto>>(emptyList())
    val gastosFlow: Flow<List<Gasto>> = _gastosFlow

    companion object {
        private const val DATABASE_NAME = "MisFinanzas.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_GASTOS = "gastos"
        private const val COLUMN_ID = "id"
        private const val COLUMN_CATEGORIA_ID = "categoria_id"
        private const val COLUMN_MONTO = "monto"
        private const val COLUMN_DESCRIPCION = "descripcion"
        private const val COLUMN_FECHA = "fecha"
    }

    init {
        actualizarGastosFlow()
    }

    override fun onCreate(db: SQLiteDatabase?) {
        val createTableQuery = """
            CREATE TABLE $TABLE_GASTOS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_CATEGORIA_ID INTEGER NOT NULL,
                $COLUMN_MONTO REAL NOT NULL,
                $COLUMN_DESCRIPCION TEXT,
                $COLUMN_FECHA TEXT NOT NULL
            )
        """.trimIndent()
        db?.execSQL(createTableQuery)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_GASTOS")
        onCreate(db)
    }

    suspend fun insertarGasto(gasto: Gasto) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(COLUMN_CATEGORIA_ID, gasto.categoriaId)
                put(COLUMN_MONTO, gasto.monto)
                put(COLUMN_DESCRIPCION, gasto.descripcion)
                put(COLUMN_FECHA, gasto.fecha)
            }
            db.insert(TABLE_GASTOS, null, values)
            actualizarGastosFlow()
        }
    }

    suspend fun eliminarGasto(id: Int) {
        withContext(Dispatchers.IO) {
            db.delete(TABLE_GASTOS, "$COLUMN_ID = ?", arrayOf(id.toString()))
            actualizarGastosFlow()
        }
    }

    private fun obtenerTodosLosGastos(): List<Gasto> {
        val gastos = mutableListOf<Gasto>()
        val cursor = db.rawQuery("SELECT * FROM $TABLE_GASTOS ORDER BY $COLUMN_ID DESC", null)

        cursor.use {
            if (it.moveToFirst()) {
                do {
                    val gasto = Gasto(
                        id = it.getInt(it.getColumnIndexOrThrow(COLUMN_ID)),
                        categoriaId = it.getInt(it.getColumnIndexOrThrow(COLUMN_CATEGORIA_ID)),
                        monto = it.getDouble(it.getColumnIndexOrThrow(COLUMN_MONTO)),
                        descripcion = it.getString(it.getColumnIndexOrThrow(COLUMN_DESCRIPCION)) ?: "",
                        fecha = it.getString(it.getColumnIndexOrThrow(COLUMN_FECHA))
                    )
                    gastos.add(gasto)
                } while (it.moveToNext())
            }
        }
        return gastos
    }

    private fun actualizarGastosFlow() {
        _gastosFlow.value = obtenerTodosLosGastos()
    }

    suspend fun obtenerTotalGeneral(): Double = withContext(Dispatchers.IO) {
        val cursor = db.rawQuery("SELECT SUM($COLUMN_MONTO) FROM $TABLE_GASTOS", null)
        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) {
                total = it.getDouble(0)
            }
        }
        total
    }

    suspend fun obtenerTotalMensualPorCategoria(categoriaId: Int): Double = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        val monthFormat = SimpleDateFormat("/MM/yyyy", Locale.getDefault())
        val monthAndYear = monthFormat.format(calendar.time)

        val cursor = db.rawQuery(
            "SELECT SUM($COLUMN_MONTO) FROM $TABLE_GASTOS WHERE $COLUMN_CATEGORIA_ID = ? AND $COLUMN_FECHA LIKE ?",
            arrayOf(categoriaId.toString(), "%$monthAndYear%")
        )

        var total = 0.0
        cursor.use {
            if (it.moveToFirst()) {
                total = it.getDouble(0)
            }
        }
        total
    }
}
