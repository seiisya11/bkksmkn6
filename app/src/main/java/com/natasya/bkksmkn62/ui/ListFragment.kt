package com.natasya.bkksmkn62.ui

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.natasya.bkksmkn62.R
import com.natasya.bkksmkn62.data.Berita
import com.natasya.bkksmkn62.data.Lowongan
import com.natasya.bkksmkn62.data.Perusahaan


/**
 * Kerangka umum satu tab list: kolom pencarian, list recycler, pull-to-refresh,
 * pagination saat scroll, dan tampilan state (loading / error / data kosong).
 */
abstract class ListFragment<T> : Fragment(R.layout.fragment_list) {
    abstract val vm: PagedViewModel<T>
    abstract fun createAdapter(): ListAdapter<T, *>

    @get:StringRes
    abstract val searchHint: Int
    open val tipeFilter: List<String> = emptyList()
    open val tampilkanCariLokasi: Boolean = false
    open fun lokasiDari(item: T): String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val searchLayout = view.findViewById<TextInputLayout>(R.id.searchLayout)
        val etSearch = view.findViewById<TextInputEditText>(R.id.etSearch)
        val filterScroll = view.findViewById<HorizontalScrollView>(R.id.filterScroll)
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroup)
        val swipe = view.findViewById<SwipeRefreshLayout>(R.id.swipe)
        val recycler = view.findViewById<RecyclerView>(R.id.recycler)
        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val stateView = view.findViewById<View>(R.id.stateView)
        val tvState = view.findViewById<TextView>(R.id.tvState)
        val btnRetry = view.findViewById<Button>(R.id.btnRetry)
        val progressMore = view.findViewById<LinearProgressIndicator>(R.id.progressMore)
        val tilLokasi = view.findViewById<TextInputLayout>(R.id.tilLokasi)
        val etLokasi = view.findViewById<TextInputEditText>(R.id.etLokasi)
        var kataLokasi = ""
        val adapter = createAdapter()
        fun daftarTersaring(): List<T>{
            val semua = vm.items.value.orEmpty()
            val kata = kataLokasi.trim()
            if (!tampilkanCariLokasi || kata.isEmpty()) return semua
            return semua.filter { lokasiDari(it)?.contains(kata, ignoreCase = true) == true }
        }

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        // --- Pencarian ---
        searchLayout.hint = getString(searchHint)
        etSearch.setText(vm.query)
        etSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                vm.query = v.text?.toString()
                vm.refresh(clear = true)
                val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(v.windowToken, 0)
                true
            } else false
        }
        etSearch.doAfterTextChanged { text ->
            if (text.isNullOrEmpty() && vm.query != null) {
                vm.query = null
                vm.refresh(clear = true)
            }
        }

        // --- Filter Tipe (Khusus Lowongan) ---
        if (tipeFilter.isNotEmpty()) {
            filterScroll.isVisible = true
            chipGroup.removeAllViews()
            tipeFilter.forEachIndexed { index, nama ->
                val chip = layoutInflater.inflate(R.layout.item_chip, chipGroup, false) as Chip
                chip.id = View.generateViewId()
                chip.text = nama
                chipGroup.addView(chip)
                val aktif = if (vm.type == null) index == 0 else vm.type == nama
                if (aktif) chipGroup.check(chip.id)
            }
            chipGroup.setOnCheckedStateChangeListener { group, ids ->
                val id = ids.firstOrNull() ?: return@setOnCheckedStateChangeListener
                val nama = group.findViewById<Chip>(id).text.toString()
                val baru = if (nama == tipeFilter.first()) null else nama
                if (baru != vm.type) {
                    vm.type = baru
                    vm.refresh(clear = true)
                }
            }
        }

        // --- Tarik untuk Refresh ---
        swipe.setColorSchemeResources(R.color.bkk_blue, R.color.bkk_orange)
        swipe.setOnRefreshListener { vm.refresh() }
        swipe.setOnChildScrollUpCallback { _, _ -> recycler.canScrollVertically(-1) }
        btnRetry.setOnClickListener { vm.refresh() }

        // --- Scroll ke bawah untuk Load More ---
        recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dy <= 0) return
                val lm = rv.layoutManager as LinearLayoutManager
                if (lm.findLastVisibleItemPosition() >= lm.itemCount - 3) vm.loadMore()
            }
        })

        fun render() {
            val kosong = daftarTersaring().isEmpty()
            val memuat = vm.loading.value == true
            val error = vm.error.value

            // Tampilkan progress bar tengah jika data kosong dan sedang memuat pertama kali
            progressBar.isVisible = kosong && memuat
            stateView.isVisible = kosong && !memuat
            tvState.text = error ?: getString(R.string.data_kosong)
            btnRetry.isVisible = error != null
        }

        tilLokasi.isVisible = tampilkanCariLokasi
        etLokasi.doAfterTextChanged { teks ->
            kataLokasi = teks?.toString().orEmpty()
            adapter.submitList(daftarTersaring())
            render()
        }
        vm.loadInitial()

        vm.items.observe(viewLifecycleOwner) {
            adapter.submitList(daftarTersaring())
            render()
        }

        vm.loading.observe(viewLifecycleOwner) { loading ->
            swipe.post { swipe.isRefreshing = loading }
            render()
        }

        vm.loadingMore.observe(viewLifecycleOwner) { progressMore.isVisible = it }

        vm.error.observe(viewLifecycleOwner) { pesan ->
            render()
            if (pesan != null && !vm.items.value.isNullOrEmpty()) {
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                vm.clearError()
            }
        }
    }

    class JobsFragment : ListFragment<Lowongan>() {
        override val vm by viewModels<JobsViewModel>()
        override val searchHint = R.string.cari_lowongan
        override val tipeFilter = listOf("Semua", "Penuh Waktu", "Kontrak", "Magang", "Paruh Waktu")
        override val tampilkanCariLokasi = true
        override fun lokasiDari(item: Lowongan) = item.location
        override fun createAdapter() = LowonganAdapter {
            DetailActivity.open(requireContext(), DetailActivity.TYPE_JOB, it.id)
        }
    }

    class NewsFragment : ListFragment<Berita>() {
        override val vm by viewModels<NewsViewModel>()
        override val searchHint = R.string.cari_berita
        override fun createAdapter() = BeritaAdapter {
            DetailActivity.open(requireContext(), DetailActivity.TYPE_NEWS, it.id)
        }
    }

    class CompaniesFragment : ListFragment<Perusahaan>() {
        override val vm by viewModels<CompaniesViewModel>()
        override val searchHint = R.string.cari_perusahaan
        override fun createAdapter() = PerusahaanAdapter {
            DetailActivity.open(requireContext(), DetailActivity.TYPE_COMPANY, it.id)
        }
    }
}
