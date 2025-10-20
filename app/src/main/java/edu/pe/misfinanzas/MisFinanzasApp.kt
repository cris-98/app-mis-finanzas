package edu.pe.misfinanzas

import android.app.Application
import edu.pe.misfinanzas.database.DatabaseHelper

class MisFinanzasApp : Application() {

    // Create a single, lazy-initialized instance of the database helper.
    val database: DatabaseHelper by lazy { DatabaseHelper(this) }

}
