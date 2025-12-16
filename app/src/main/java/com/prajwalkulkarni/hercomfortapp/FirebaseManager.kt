package com.prajwalkulkarni.hercomfortapp

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.util.*

class FirebaseManager {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    // Collections
    private val USERS_COLLECTION = "users"
    private val PRODUCTS_COLLECTION = "products"
    private val ORDERS_COLLECTION = "orders"
    private val CART_COLLECTION = "cart"
    private val DOCTORS_COLLECTION = "doctors"
    private val ARTICLES_COLLECTION = "articles"
    private val PERIOD_LOGS_COLLECTION = "period_logs"
    private val APPOINTMENTS_COLLECTION = "appointments"

    // User Management
    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    suspend fun createUserProfile(userId: String, userData: Map<String, Any>) {
        db.collection(USERS_COLLECTION).document(userId).set(userData).await()
    }

    suspend fun getUserProfile(userId: String): Map<String, Any>? {
        return try {
            db.collection(USERS_COLLECTION).document(userId).get().await().data
        } catch (e: Exception) {
            null
        }
    }

    // Product Management
    suspend fun getProducts(): List<Product> {
        return try {
            val snapshot = db.collection(PRODUCTS_COLLECTION).get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getProductsByCategory(category: String): List<Product> {
        return try {
            val snapshot = db.collection(PRODUCTS_COLLECTION)
                .whereEqualTo("category", category)
                .get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchProducts(query: String): List<Product> {
        return try {
            val snapshot = db.collection(PRODUCTS_COLLECTION)
                .whereGreaterThanOrEqualTo("name", query)
                .whereLessThanOrEqualTo("name", query + '\uf8ff')
                .get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Product::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Cart Management
    suspend fun addToCart(userId: String, productId: String, quantity: Int = 1) {
        // Find product with vendor information
        val product = findProductById(productId)
        
        val cartItem = mapOf(
            "productId" to productId,
            "quantity" to quantity,
            "addedAt" to Date(),
            "vendorId" to (product?.vendorId ?: ""),
            "vendorName" to (product?.vendorName ?: ""),
            "productName" to (product?.name ?: ""),
            "productPrice" to (product?.price ?: 0.0),
            "imageUrl" to (product?.imageUrl ?: "")
        )
        
        db.collection(USERS_COLLECTION)
            .document(userId)
            .collection(CART_COLLECTION)
            .document(productId)
            .set(cartItem).await()
    }
    
    private suspend fun findProductById(productId: String): Product? {
        val db = FirebaseFirestore.getInstance()
        val vendorsSnapshot = db.collection("vendors").get().await()
        for (vendorDoc in vendorsSnapshot.documents) {
            val vendorId = vendorDoc.id
            val vendorData = vendorDoc.data
            val vendorName = vendorData?.get("name")?.toString() ?: "Unknown Vendor"
            
            try {
                val productDoc = db.collection("vendors").document(vendorId).collection("products").document(productId).get().await()
                if (productDoc.exists()) {
                    val productData = productDoc.data ?: return null
                    return Product(
                        id = productId,
                        name = productData["name"]?.toString() ?: "",
                        description = productData["description"]?.toString() ?: "",
                        price = productData["price"]?.toString()?.toDoubleOrNull() ?: 0.0,
                        category = productData["category"]?.toString() ?: "",
                        imageUrl = productData["imageUrl"]?.toString() ?: "",
                        rating = productData["rating"]?.toString()?.toFloatOrNull() ?: 0f,
                        vendorId = vendorId,
                        vendorName = vendorName
                    )
                }
            } catch (e: Exception) {
                // Continue searching in other vendors
                continue
            }
        }
        return null
    }

    suspend fun getCartItems(userId: String): List<CartItem> {
        return try {
            val snapshot = db.collection(USERS_COLLECTION)
                .document(userId)
                .collection(CART_COLLECTION)
                .get().await()
            
            val cartItems = mutableListOf<CartItem>()
            for (doc in snapshot.documents) {
                val productId = doc.getString("productId")
                val quantity = doc.getLong("quantity")?.toInt() ?: 0
                
                if (productId != null) {
                    val product = getProductById(productId)
                    if (product != null) {
                        cartItems.add(CartItem(product, quantity))
                    }
                }
            }
            cartItems
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updateCartItemQuantity(userId: String, productId: String, quantity: Int) {
        if (quantity <= 0) {
            removeFromCart(userId, productId)
        } else {
            db.collection(USERS_COLLECTION)
                .document(userId)
                .collection(CART_COLLECTION)
                .document(productId)
                .update("quantity", quantity).await()
        }
    }

    suspend fun removeFromCart(userId: String, productId: String) {
        db.collection(USERS_COLLECTION)
            .document(userId)
            .collection(CART_COLLECTION)
            .document(productId)
            .delete().await()
    }

    suspend fun clearCart(userId: String) {
        val snapshot = db.collection(USERS_COLLECTION)
            .document(userId)
            .collection(CART_COLLECTION)
            .get().await()
        
        for (doc in snapshot.documents) {
            doc.reference.delete().await()
        }
    }

    private suspend fun getProductById(productId: String): Product? {
        return try {
            db.collection(PRODUCTS_COLLECTION).document(productId).get().await()
                .toObject(Product::class.java)?.copy(id = productId)
        } catch (e: Exception) {
            null
        }
    }

    // Order Management
    suspend fun createOrder(userId: String, orderData: Map<String, Any>): String {
        val orderRef = db.collection(ORDERS_COLLECTION).add(orderData).await()
        return orderRef.id
    }

    suspend fun getUserOrders(userId: String): List<Order> {
        return try {
            val snapshot = db.collection(ORDERS_COLLECTION)
                .whereEqualTo("userId", userId)
                .orderBy("orderDate", Query.Direction.DESCENDING)
                .get().await()
            
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(orderNumber = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getOrderById(orderId: String): Order? {
        return try {
            db.collection(ORDERS_COLLECTION).document(orderId).get().await()
                .toObject(Order::class.java)?.copy(orderNumber = orderId)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: String) {
        db.collection(ORDERS_COLLECTION).document(orderId)
            .update("status", status).await()
    }

    // Doctor Management
    suspend fun getDoctors(): List<Doctor> {
        return try {
            val snapshot = db.collection(DOCTORS_COLLECTION).get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Doctor::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchDoctors(query: String): List<Doctor> {
        return try {
            val snapshot = db.collection(DOCTORS_COLLECTION)
                .whereGreaterThanOrEqualTo("name", query)
                .whereLessThanOrEqualTo("name", query + '\uf8ff')
                .get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Doctor::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Appointment Management
    suspend fun bookAppointment(userId: String, doctorId: String, appointmentData: Map<String, Any>): String {
        val appointmentRef = db.collection(APPOINTMENTS_COLLECTION).add(appointmentData).await()
        return appointmentRef.id
    }

    suspend fun getUserAppointments(userId: String): List<Map<String, Any>> {
        return try {
            val snapshot = db.collection(APPOINTMENTS_COLLECTION)
                .whereEqualTo("userId", userId)
                .orderBy("appointmentDate", Query.Direction.DESCENDING)
                .get().await()
            
            snapshot.documents.mapNotNull { doc ->
                doc.data?.toMutableMap()?.apply { put("id", doc.id) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Article Management
    suspend fun getArticles(): List<Article> {
        return try {
            val snapshot = db.collection(ARTICLES_COLLECTION).get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Article::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun searchArticles(query: String): List<Article> {
        return try {
            val snapshot = db.collection(ARTICLES_COLLECTION)
                .whereGreaterThanOrEqualTo("title", query)
                .whereLessThanOrEqualTo("title", query + '\uf8ff')
                .get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Article::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun bookmarkArticle(userId: String, articleId: String) {
        val bookmarkData = mapOf(
            "articleId" to articleId,
            "bookmarkedAt" to Date()
        )
        
        db.collection(USERS_COLLECTION)
            .document(userId)
            .collection("bookmarks")
            .document(articleId)
            .set(bookmarkData).await()
    }

    suspend fun removeBookmark(userId: String, articleId: String) {
        db.collection(USERS_COLLECTION)
            .document(userId)
            .collection("bookmarks")
            .document(articleId)
            .delete().await()
    }

    suspend fun getBookmarkedArticles(userId: String): List<Article> {
        return try {
            val snapshot = db.collection(USERS_COLLECTION)
                .document(userId)
                .collection("bookmarks")
                .get().await()
            
            val articles = mutableListOf<Article>()
            for (doc in snapshot.documents) {
                val articleId = doc.getString("articleId")
                if (articleId != null) {
                    val article = getArticleById(articleId)
                    if (article != null) {
                        articles.add(article)
                    }
                }
            }
            articles
        } catch (e: Exception) {
            emptyList()
        }
    }

    private suspend fun getArticleById(articleId: String): Article? {
        return try {
            db.collection(ARTICLES_COLLECTION).document(articleId).get().await()
                .toObject(Article::class.java)?.copy(id = articleId)
        } catch (e: Exception) {
            null
        }
    }

    // Period Tracking
    suspend fun logPeriod(userId: String, periodData: Map<String, Any>) {
        db.collection(USERS_COLLECTION)
            .document(userId)
            .collection(PERIOD_LOGS_COLLECTION)
            .add(periodData).await()
    }

    suspend fun getPeriodLogs(userId: String): List<Map<String, Any>> {
        return try {
            val snapshot = db.collection(USERS_COLLECTION)
                .document(userId)
                .collection(PERIOD_LOGS_COLLECTION)
                .orderBy("date", Query.Direction.DESCENDING)
                .get().await()
            
            snapshot.documents.mapNotNull { doc ->
                doc.data?.toMutableMap()?.apply { put("id", doc.id) }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updateUserPeriodSettings(userId: String, settings: Map<String, Any>) {
        db.collection(USERS_COLLECTION).document(userId)
            .update("periodSettings", settings).await()
    }

    // Initialize sample data
    suspend fun initializeSampleData() {
        // Only initialize if collections are empty
        val productsSnapshot = db.collection(PRODUCTS_COLLECTION).limit(1).get().await()
        if (productsSnapshot.isEmpty) {
            initializeProducts()
        }

        val doctorsSnapshot = db.collection(DOCTORS_COLLECTION).limit(1).get().await()
        if (doctorsSnapshot.isEmpty) {
            initializeDoctors()
        }

        val articlesSnapshot = db.collection(ARTICLES_COLLECTION).limit(1).get().await()
        if (articlesSnapshot.isEmpty) {
            initializeArticles()
        }
    }

    private suspend fun initializeProducts() {
        val products = listOf(
            Product("1", "Always Ultra Thin Pads", "Ultra-thin pads with wings for maximum comfort", 299.0, "Pads", "https://example.com/pad1.jpg", 4.5f),
            Product("2", "Tampax Pearl Tampons", "Smooth applicator tampons for comfortable insertion", 399.0, "Tampons", "https://example.com/tampon1.jpg", 4.3f),
            Product("3", "Stayfree Secure Pads", "Extra long pads with secure fit", 249.0, "Pads", "https://example.com/pad2.jpg", 4.2f),
            Product("4", "Whisper Ultra Soft", "Ultra-soft cotton pads for sensitive skin", 279.0, "Pads", "https://example.com/pad3.jpg", 4.4f),
            Product("5", "OB Tampons Regular", "Compact tampons without applicator", 199.0, "Tampons", "https://example.com/tampon2.jpg", 4.1f),
            Product("6", "Carefree Panty Liners", "Daily panty liners for freshness", 149.0, "Liners", "https://example.com/liner1.jpg", 4.0f),
            Product("7", "Heating Pad for Cramps", "Electric heating pad for menstrual cramps", 799.0, "Accessories", "https://example.com/heating1.jpg", 4.8f),
            Product("8", "Menstrual Cup", "Reusable silicone menstrual cup", 899.0, "Cups", "https://example.com/cup1.jpg", 4.6f),
            Product("9", "Period Underwear", "Absorbent period underwear", 599.0, "Underwear", "https://example.com/underwear1.jpg", 4.7f),
            Product("10", "Pain Relief Tablets", "Ibuprofen tablets for period pain", 199.0, "Medicine", "https://example.com/medicine1.jpg", 4.3f)
        )

        for (product in products) {
            db.collection(PRODUCTS_COLLECTION).add(product).await()
        }
    }

    private suspend fun initializeDoctors() {
        val doctors = listOf(
            Doctor("1", "Dr. Priya Sharma", "Gynecologist", "MBBS, MD - Obstetrics & Gynecology", "4.8", "2.5 km", "Available Today", "800", "Dr. Priya is a senior gynecologist with 15+ years of experience in women's health."),
            Doctor("2", "Dr. Anjali Patel", "Gynecologist", "MBBS, MS - Obstetrics & Gynecology", "4.6", "1.8 km", "Available Tomorrow", "1000", "Dr. Anjali specializes in reproductive health and fertility treatments."),
            Doctor("3", "Dr. Meera Reddy", "Gynecologist", "MBBS, DGO, Fellowship in Reproductive Medicine", "4.9", "3.2 km", "Available Today", "1200", "Dr. Meera is an expert in menstrual disorders and hormonal treatments."),
            Doctor("4", "Dr. Kavita Singh", "Gynecologist", "MBBS, MD - Obstetrics & Gynecology", "4.5", "4.1 km", "Available Tomorrow", "900", "Dr. Kavita has extensive experience in adolescent gynecology."),
            Doctor("5", "Dr. Sunita Verma", "Gynecologist", "MBBS, MS - Obstetrics & Gynecology", "4.7", "2.8 km", "Available Today", "1100", "Dr. Sunita specializes in PCOS and menstrual health management.")
        )

        for (doctor in doctors) {
            db.collection(DOCTORS_COLLECTION).add(doctor).await()
        }
    }

    private suspend fun initializeArticles() {
        val articles = listOf(
            Article("1", "Understanding Your Menstrual Cycle", "Learn about the phases of your menstrual cycle and what to expect during each phase.", "Dr. Priya Sharma", "5 min read", "https://example.com/article1.jpg", "Health Tips"),
            Article("2", "Natural Remedies for Period Pain", "Discover effective natural ways to manage menstrual cramps and discomfort.", "Dr. Anjali Patel", "7 min read", "https://example.com/article2.jpg", "Pain Management"),
            Article("3", "Nutrition During Your Period", "What to eat and avoid during menstruation for better health and comfort.", "Dr. Meera Reddy", "6 min read", "https://example.com/article3.jpg", "Nutrition"),
            Article("4", "PCOS: Symptoms and Management", "Understanding Polycystic Ovary Syndrome and how to manage its symptoms.", "Dr. Kavita Singh", "8 min read", "https://example.com/article4.jpg", "Health Tips"),
            Article("5", "Menstrual Hygiene Best Practices", "Essential hygiene tips for maintaining health during your period.", "Dr. Sunita Verma", "4 min read", "https://example.com/article5.jpg", "Hygiene"),
            Article("6", "Exercise During Your Period", "Safe and beneficial exercises you can do during menstruation.", "Dr. Priya Sharma", "6 min read", "https://example.com/article6.jpg", "Fitness"),
            Article("7", "Mental Health and Menstruation", "How your menstrual cycle affects your mood and mental well-being.", "Dr. Anjali Patel", "7 min read", "https://example.com/article7.jpg", "Mental Health"),
            Article("8", "Choosing the Right Menstrual Product", "A comprehensive guide to selecting the best menstrual products for you.", "Dr. Meera Reddy", "9 min read", "https://example.com/article8.jpg", "Product Guide")
        )

        for (article in articles) {
            db.collection(ARTICLES_COLLECTION).add(article).await()
        }
    }
} 