package com.natasya.bkksmkn62.ui

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.natasya.bkksmkn62.R
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity(){
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()// tmpil sampai ke belakang status bar (wajib di android 15+)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        //ambi view dari layput dengan findviewbyid
        val rootMain = findViewById<View>(R.id.rootMain)
        val appBar = findViewById<AppBarLayout>(R.id.appBar)
        val pager = findViewById<ViewPager2>(R.id.pager)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        //beri jarak diatas header sebesar tinggi status bar (jam, sinya, baterai)
        //supaya logo tidak menabrak, latar header yng putih ikut sampai keatas.
        ViewCompat.setOnApplyWindowInsetsListener(rootMain){ _, insets ->
            val atas = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            ).top
            appBar.updatePadding(top = atas)
            insets //dikembalikan apa adanya jadi navigasi bawah mengatur jaraknya sndirii
        }
        // urutan menu navigasi bawah = urutan halaman
        val menuHalaman = listOf(R.id.nav_jobs, R.id.nav_news, R.id.nav_companies)

        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = menuHalaman.size
            override fun createFragment(position: Int): Fragment = when (position) {
                0 -> ListFragment.JobsFragment()
                1 -> ListFragment.NewsFragment()
                else -> ListFragment.CompaniesFragment()
            }
        }
        pager.isUserInputEnabled = false // pindah halaman lewat navigasi bawah saja
        pager.offscreenPageLimit = menuHalaman.size

        bottomNav.setOnItemSelectedListener { item ->
            val index = menuHalaman.indexOf(item.itemId)
            if (index <0 ) return@setOnItemSelectedListener false
            pager.setCurrentItem(index, false)
            appBar.setExpanded(true, true) // header logo muncul lagi
            true
        }
    }
}