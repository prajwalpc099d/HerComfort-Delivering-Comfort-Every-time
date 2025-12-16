# Firebase Setup Guide for HerComfort App

## 🚀 Overview
This guide will help you set up Firebase for the HerComfort app to enable real-time data storage, user authentication, and cloud functionality.

## 📋 Prerequisites
- Google account
- Android Studio
- HerComfort app project
- Basic understanding of Firebase services

## 🔧 Step 1: Create Firebase Project

### 1.1 Go to Firebase Console
1. Visit [Firebase Console](https://console.firebase.google.com/)
2. Click "Create a project" or "Add project"
3. Enter project name: `HerComfortApp`
4. Choose whether to enable Google Analytics (recommended)
5. Click "Create project"

### 1.2 Configure Project Settings
1. Click the gear icon ⚙️ next to "Project Overview"
2. Select "Project settings"
3. Note down your **Project ID** (you'll need this later)

## 🔐 Step 2: Enable Authentication

### 2.1 Set up Authentication
1. In Firebase Console, go to "Authentication" in the left sidebar
2. Click "Get started"
3. Go to "Sign-in method" tab
4. Enable the following providers:
   - **Email/Password** (for basic email/password login)
   - **Phone** (for phone number authentication)
   - **Google** (for Google Sign-In)

### 2.2 Configure Phone Authentication
1. Click on "Phone" provider
2. Enable it
3. Add your test phone numbers (for development)
4. Save

### 2.3 Configure Google Sign-In
1. Click on "Google" provider
2. Enable it
3. Add your support email
4. Save

## 🗄️ Step 3: Set up Firestore Database

### 3.1 Create Database
1. Go to "Firestore Database" in the left sidebar
2. Click "Create database"
3. Choose "Start in test mode" (for development)
4. Select a location closest to your users (e.g., `asia-south1` for India)
5. Click "Done"

### 3.2 Set up Security Rules
1. Go to "Rules" tab in Firestore
2. Replace the default rules with:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can read/write their own data
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      
      // Users can manage their own cart
      match /cart/{document=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
      
      // Users can manage their own bookmarks
      match /bookmarks/{document=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
      
      // Users can manage their own period logs
      match /period_logs/{document=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
    
    // Public read access for products, doctors, articles
    match /products/{productId} {
      allow read: if true;
      allow write: if false; // Only admin can write
    }
    
    match /doctors/{doctorId} {
      allow read: if true;
      allow write: if false; // Only admin can write
    }
    
    match /articles/{articleId} {
      allow read: if true;
      allow write: if false; // Only admin can write
    }
    
    // Users can read/write their own orders
    match /orders/{orderId} {
      allow read, write: if request.auth != null && 
        resource.data.userId == request.auth.uid;
    }
    
    // Users can read/write their own appointments
    match /appointments/{appointmentId} {
      allow read, write: if request.auth != null && 
        resource.data.userId == request.auth.uid;
    }
  }
}
```

3. Click "Publish"

## 📱 Step 4: Add Android App to Firebase

### 4.1 Register Android App
1. In Project settings, click "Add app" and select Android
2. Enter Android package name: `com.prajwalkulkarni.hercomfortapp`
3. Enter app nickname: `HerComfort`
4. Click "Register app"

### 4.2 Download Configuration File
1. Download the `google-services.json` file
2. Place it in the `app/` directory of your Android project
3. Click "Next"

### 4.3 Add Firebase SDK
The necessary dependencies are already added to your `build.gradle` files.

## 🔧 Step 5: Update Android Configuration

### 5.1 Verify google-services.json
Make sure `google-services.json` is in the correct location:
```
HerComfortApp/
  app/
    google-services.json  ← This file should be here
```

### 5.2 Check Dependencies
Your `app/build.gradle.kts` should already have:
```kotlin
plugins {
    id("com.google.gms.google-services")
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:32.7.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-firestore-ktx")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
}
```

## 🗂️ Step 6: Database Structure

### 6.1 Collections Overview
Your Firestore will have these collections:

```
firestore/
├── users/
│   ├── {userId}/
│   │   ├── profile: {name, email, phone, etc.}
│   │   ├── cart/
│   │   │   └── {productId}: {productId, quantity, addedAt}
│   │   ├── bookmarks/
│   │   │   └── {articleId}: {articleId, bookmarkedAt}
│   │   └── period_logs/
│   │       └── {logId}: {date, symptoms, flow, etc.}
├── products/
│   └── {productId}: {name, description, price, category, etc.}
├── doctors/
│   └── {doctorId}: {name, specialization, rating, etc.}
├── articles/
│   └── {articleId}: {title, content, author, category, etc.}
├── orders/
│   └── {orderId}: {userId, items, total, status, etc.}
└── appointments/
    └── {appointmentId}: {userId, doctorId, date, status, etc.}
```

### 6.2 Sample Data Structure

#### Products Collection
```json
{
  "id": "1",
  "name": "Always Ultra Thin Pads",
  "description": "Ultra-thin pads with wings for maximum comfort",
  "price": 299.0,
  "category": "Pads",
  "imageUrl": "https://example.com/pad1.jpg",
  "rating": 4.5
}
```

#### Users Collection
```json
{
  "name": "Priya Sharma",
  "email": "priya@example.com",
  "phone": "+919876543210",
  "address": "123 Main Street, Mumbai",
  "periodSettings": {
    "cycleLength": 28,
    "periodLength": 5,
    "lastPeriod": "2024-01-15"
  }
}
```

#### Orders Collection
```json
{
  "userId": "user123",
  "orderDate": "2024-01-20T10:30:00Z",
  "status": "Confirmed",
  "totalAmount": 1516.0,
  "deliveryFee": 20.0,
  "subtotal": 1496.0,
  "deliveryAddress": "123 Main Street, Mumbai",
  "paymentMethod": "UPI: user@upi",
  "estimatedDelivery": "10 minutes"
}
```

## 🚀 Step 7: Testing the Setup

### 7.1 Test Authentication
1. Run the app
2. Try to sign up with email/password
3. Check Firebase Console → Authentication → Users
4. Verify user is created

### 7.2 Test Database Operations
1. Browse products in the app
2. Add items to cart
3. Check Firestore → users → {userId} → cart
4. Verify cart items are saved

### 7.3 Test Sample Data
The app will automatically create sample data on first run:
- 10 products across different categories
- 5 doctors with specialties
- 8 health articles

## 🔒 Step 8: Production Security

### 8.1 Update Security Rules
Before going to production, update Firestore rules:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // More restrictive rules for production
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
    
    // Add rate limiting and validation
    match /orders/{orderId} {
      allow create: if request.auth != null && 
        request.auth.uid == resource.data.userId &&
        request.time < timestamp.date(2025, 12, 31);
      allow read, update: if request.auth != null && 
        resource.data.userId == request.auth.uid;
    }
  }
}
```

### 8.2 Enable App Check
1. Go to Firebase Console → App Check
2. Enable App Check for your app
3. Add the necessary dependencies

### 8.3 Set up Monitoring
1. Enable Crashlytics
2. Set up Performance Monitoring
3. Configure Analytics events

## 🛠️ Step 9: Admin Panel (Optional)

### 9.1 Create Admin Functions
For managing products, doctors, and articles, you can:
1. Use Firebase Console directly
2. Create a simple admin web app
3. Use Firebase Extensions for e-commerce

### 9.2 Data Management
```javascript
// Example: Add a new product
db.collection('products').add({
  name: "New Product",
  description: "Product description",
  price: 299.0,
  category: "Pads",
  imageUrl: "https://example.com/image.jpg",
  rating: 4.5,
  inStock: true
});
```

## 📊 Step 10: Analytics and Monitoring

### 10.1 Enable Analytics
1. Go to Firebase Console → Analytics
2. Enable Google Analytics
3. Set up custom events for:
   - Product views
   - Add to cart actions
   - Purchase completions
   - Doctor bookings

### 10.2 Monitor Usage
1. Check Authentication → Users for sign-ups
2. Monitor Firestore usage in Usage tab
3. Set up alerts for high usage

## 🚨 Troubleshooting

### Common Issues:

1. **google-services.json not found**
   - Ensure file is in `app/` directory
   - Clean and rebuild project

2. **Authentication not working**
   - Check if providers are enabled in Firebase Console
   - Verify SHA-1 fingerprint is added

3. **Database permission denied**
   - Check Firestore security rules
   - Ensure user is authenticated

4. **Coroutines not working**
   - Add `kotlinx-coroutines-play-services` dependency
   - Use `lifecycleScope.launch` for UI operations

### Debug Commands:
```bash
# Check Firebase connection
adb logcat | grep Firebase

# Test Firestore rules
firebase firestore:rules:test rules.rules
```

## 📞 Support

If you encounter issues:
1. Check Firebase Console for error messages
2. Review Android logs in Android Studio
3. Consult Firebase documentation
4. Check the app's error handling in `FirebaseManager.kt`

## 🎉 Congratulations!

Your HerComfort app is now fully integrated with Firebase! The app will:
- ✅ Store user data securely
- ✅ Manage shopping cart in real-time
- ✅ Track orders and deliveries
- ✅ Store period tracking data
- ✅ Manage doctor appointments
- ✅ Handle article bookmarks
- ✅ Provide real-time updates

The app is now ready for production deployment! 🚀 