package com.univalle.practica4

import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.univalle.practica4.databinding.ActivityMainBinding
import com.univalle.practica4.databinding.DialogProductFormBinding
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val disposables = CompositeDisposable()
    private val apiService = RetrofitClient.apiService

    private lateinit var adapter: ProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        observarDatos()

        binding.fabAdd.setOnClickListener {
            showProductFormDialog(existingProduct = null)
        }
    }

    private fun setupRecyclerView() {
        adapter = ProductAdapter(
            onEditClick = { product -> showProductFormDialog(existingProduct = product) },
            onDeleteClick = { product -> confirmDelete(product) }
        )
        binding.recyclerViewProducts.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewProducts.adapter = adapter
    }

    /**
     * Hace polling cada 10s al endpoint GET /products (igual que en el
     * código original) pero ahora sí con los schedulers aplicados a la
     * cadena que realmente se suscribe.
     */
    private fun observarDatos() {
        val disposable = pollProducts()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { listaDatos ->
                    binding.textViewResultado.text = ""
                    binding.textViewEmpty.visibility =
                        if (listaDatos.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
                    adapter.submitList(listaDatos)
                },
                { error ->
                    binding.textViewResultado.text = "Error: ${error.message}"
                }
            )
        disposables.add(disposable)
    }

    private fun pollProducts(): Observable<List<Product>> =
        Observable.interval(0, 10, TimeUnit.SECONDS)
            .flatMap<List<Product>> { apiService.getProducts() }
            .distinctUntilChanged()

    // ---------- CREATE / UPDATE ----------

    private fun showProductFormDialog(existingProduct: Product?) {
        val dialogBinding = DialogProductFormBinding.inflate(LayoutInflater.from(this))

        existingProduct?.let {
            dialogBinding.editTextName.setText(it.name)
            dialogBinding.editTextPrice.setText(it.price.toString())
            dialogBinding.editTextDescription.setText(it.description)
        }

        val title = if (existingProduct == null) "Nuevo producto" else "Editar producto"

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(dialogBinding.root)
            .setPositiveButton("Guardar") { _, _ ->
                val name = dialogBinding.editTextName.text.toString().trim()
                val priceText = dialogBinding.editTextPrice.text.toString().trim()
                val description = dialogBinding.editTextDescription.text.toString().trim()

                if (!validarFormulario(dialogBinding, name, priceText)) return@setPositiveButton

                val price = priceText.toDouble()

                if (existingProduct == null) {
                    crearProducto(CreateProductDto(name, price, description))
                } else {
                    actualizarProducto(
                        existingProduct.product_id,
                        UpdateProductDto(name, price, description)
                    )
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun validarFormulario(
        binding: DialogProductFormBinding,
        name: String,
        priceText: String
    ): Boolean {
        var isValid = true
        if (name.isEmpty()) {
            binding.editTextName.error = "El nombre es obligatorio"
            isValid = false
        }
        val price = priceText.toDoubleOrNull()
        if (price == null) {
            binding.editTextPrice.error = "Precio inválido"
            isValid = false
        }
        return isValid
    }

    private fun crearProducto(dto: CreateProductDto) {
        val disposable = apiService.createProduct(dto)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { binding.textViewResultado.text = "" },
                { error -> binding.textViewResultado.text = "Error al crear: ${error.message}" }
            )
        disposables.add(disposable)
    }

    private fun actualizarProducto(id: Int, dto: UpdateProductDto) {
        val disposable = apiService.updateProduct(id, dto)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { binding.textViewResultado.text = "" },
                { error -> binding.textViewResultado.text = "Error al actualizar: ${error.message}" }
            )
        disposables.add(disposable)
    }

    // ---------- DELETE ----------

    private fun confirmDelete(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar producto")
            .setMessage("¿Seguro que deseas eliminar \"${product.name}\"?")
            .setPositiveButton("Eliminar") { _, _ -> eliminarProducto(product.product_id) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarProducto(id: Int) {
        val disposable = apiService.deleteProduct(id)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { binding.textViewResultado.text = "" },
                { error -> binding.textViewResultado.text = "Error al eliminar: ${error.message}" }
            )
        disposables.add(disposable)
    }

    override fun onDestroy() {
        super.onDestroy()
        disposables.clear()
    }
}
