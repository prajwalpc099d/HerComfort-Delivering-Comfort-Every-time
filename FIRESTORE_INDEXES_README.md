# Firestore Indexes for HerComfort App

This document explains the Firestore indexes required for the HerComfort app ecosystem and how to deploy them.

## 🚨 Index Error Resolution

If you're seeing errors like:
```
The query requires an index. You can create it here: https://console.firebase.google.com/...
```

This means you need to deploy the Firestore indexes. Follow the deployment instructions below.

## 📋 Index Overview

The `firestore.indexes.json` file contains comprehensive indexes for all query patterns used in the HerComfort app ecosystem:

### Orders Collection Indexes
- **vendorId + orderDate (DESC)** - For vendor order management
- **userId + orderDate (DESC)** - For user order history
- **deliveryPartnerId + orderDate (DESC)** - For delivery partner order tracking
- **status + orderDate (DESC)** - For order status filtering
- **vendorId + status + orderDate (DESC)** - For vendor order filtering
- **deliveryPartnerId + status + orderDate (DESC)** - For delivery partner order filtering

### Products Collection Indexes
- **vendorId + category + name** - For vendor product management
- **category + price** - For product browsing and filtering
- **vendorId + isActive + createdAt (DESC)** - For vendor active products

### Delivery Assignments Indexes
- **deliveryPartnerId + status + createdAt (DESC)** - For delivery partner assignments
- **orderId + status** - For order assignment tracking

### Health & Wellness Indexes
- **Period logs by userId + date (DESC)** - For period tracking
- **Mood logs by userId + date (DESC)** - For mood tracking
- **Mood logs by userId + mood + date (DESC)** - For mood analysis
- **Symptoms by userId + date (DESC)** - For symptom tracking

### Content Indexes
- **Articles by category + publishedAt (DESC)** - For article browsing
- **Articles by isPublished + publishedAt (DESC)** - For published articles
- **Doctors by specialization + rating (DESC)** - For doctor finder
- **Doctors by city + specialization + rating (DESC)** - For location-based doctor search

### User Experience Indexes
- **Notifications by userId + createdAt (DESC)** - For user notifications
- **Notifications by vendorId + createdAt (DESC)** - For vendor notifications
- **Notifications by deliveryPartnerId + createdAt (DESC)** - For delivery partner notifications
- **Bookmarks by userId + bookmarkedAt (DESC)** - For user bookmarks
- **Chatbot by userId + timestamp (DESC)** - For chat history

### Analytics & Business Indexes
- **Earnings by deliveryPartnerId + date (DESC)** - For delivery partner earnings
- **Earnings by vendorId + date (DESC)** - For vendor earnings
- **Analytics by userId + date (DESC)** - For user analytics
- **Analytics by vendorId + date (DESC)** - For vendor analytics
- **Health insights by userId + createdAt (DESC)** - For user health insights

### Appointment & Location Indexes
- **Appointments by userId + appointmentDate** - For user appointments
- **Appointments by doctorId + appointmentDate** - For doctor appointments
- **Locations by userId + timestamp (DESC)** - For user location tracking
- **Locations by deliveryPartnerId + timestamp (DESC)** - For delivery tracking

## 🚀 Deployment Instructions

### Option 1: Using the Deployment Script (Recommended)

1. **Install Firebase CLI** (if not already installed):
   ```bash
   npm install -g firebase-tools
   ```

2. **Login to Firebase**:
   ```bash
   firebase login
   ```

3. **Deploy the indexes**:
   ```bash
   ./deploy_indexes.sh
   ```

### Option 2: Manual Deployment

1. **Deploy indexes directly**:
   ```bash
   firebase deploy --only firestore:indexes
   ```

### Option 3: Firebase Console

1. Go to [Firebase Console](https://console.firebase.google.com/project/hercomfortapp/firestore/indexes)
2. Click "Add Index"
3. Manually create each index from the list above

## ⏱️ Index Creation Time

- **Simple indexes**: 1-2 minutes
- **Composite indexes**: 2-5 minutes
- **Large collections**: 5-10 minutes

You can monitor progress in the Firebase Console.

## 🔍 Verifying Index Creation

1. Go to [Firebase Console > Firestore > Indexes](https://console.firebase.google.com/project/hercomfortapp/firestore/indexes)
2. Check that all indexes show "Enabled" status
3. Look for any "Building" status - these are still being created

## 🛠️ Troubleshooting

### Common Issues

1. **"Index already exists"** - This is normal, the deployment will skip existing indexes
2. **"Permission denied"** - Make sure you're logged in with the correct Firebase account
3. **"Project not found"** - Verify your Firebase project configuration

### Checking Project Configuration

```bash
# Check current project
firebase projects:list

# Set project if needed
firebase use hercomfortapp
```

### Re-deploying Specific Indexes

If you need to re-deploy specific indexes:

```bash
# Deploy only indexes
firebase deploy --only firestore:indexes

# Or deploy everything
firebase deploy
```

## 📊 Performance Impact

- **Read queries**: Will be much faster with proper indexes
- **Write operations**: Minimal impact (indexes are updated automatically)
- **Storage**: Indexes use additional storage but improve query performance significantly

## 🔄 Updating Indexes

If you add new query patterns to your app:

1. Add the new index to `firestore.indexes.json`
2. Run the deployment script again
3. The new indexes will be created alongside existing ones

## 📝 Best Practices

1. **Monitor index usage** in Firebase Console
2. **Remove unused indexes** to save storage costs
3. **Test queries** after index deployment
4. **Use compound indexes** for complex queries
5. **Order fields** by selectivity (most selective first)

## 🆘 Support

If you encounter issues:

1. Check the [Firebase Documentation](https://firebase.google.com/docs/firestore/query-data/indexing)
2. Review the [Firestore Indexing Best Practices](https://firebase.google.com/docs/firestore/query-data/index-overview)
3. Monitor the [Firebase Status Page](https://status.firebase.google.com/)

---

**Note**: After deploying indexes, your app queries should work without the "requires an index" errors. The indexes will improve query performance significantly across all three apps (main app, vendor app, and delivery partner app). 