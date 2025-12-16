#!/bin/bash

# Deploy Firestore Indexes for HerComfort App
# This script deploys the Firestore indexes to Firebase

echo "🚀 Deploying Firestore indexes for HerComfort App..."

# Check if firebase CLI is installed
if ! command -v firebase &> /dev/null; then
    echo "❌ Firebase CLI is not installed. Please install it first:"
    echo "npm install -g firebase-tools"
    exit 1
fi

# Check if user is logged in to Firebase
if ! firebase projects:list &> /dev/null; then
    echo "❌ Not logged in to Firebase. Please login first:"
    echo "firebase login"
    exit 1
fi

# Deploy the indexes
echo "📊 Deploying indexes..."
firebase deploy --only firestore:indexes

if [ $? -eq 0 ]; then
    echo "✅ Firestore indexes deployed successfully!"
    echo ""
    echo "📋 Indexes created:"
    echo "  • Orders by vendorId + orderDate (DESC)"
    echo "  • Orders by userId + orderDate (DESC)"
    echo "  • Orders by deliveryPartnerId + orderDate (DESC)"
    echo "  • Orders by status + orderDate (DESC)"
    echo "  • Orders by vendorId + status + orderDate (DESC)"
    echo "  • Orders by deliveryPartnerId + status + orderDate (DESC)"
    echo "  • Delivery assignments by deliveryPartnerId + status + createdAt (DESC)"
    echo "  • Delivery assignments by orderId + status"
    echo "  • Products by vendorId + category + name"
    echo "  • Products by category + price"
    echo "  • Products by vendorId + isActive + createdAt (DESC)"
    echo "  • Articles by category + publishedAt (DESC)"
    echo "  • Articles by isPublished + publishedAt (DESC)"
    echo "  • Doctors by specialization + rating (DESC)"
    echo "  • Doctors by city + specialization + rating (DESC)"
    echo "  • Period logs by userId + date (DESC)"
    echo "  • Mood logs by userId + date (DESC)"
    echo "  • Mood logs by userId + mood + date (DESC)"
    echo "  • Symptoms by userId + date (DESC)"
    echo "  • Notifications by userId + createdAt (DESC)"
    echo "  • Notifications by vendorId + createdAt (DESC)"
    echo "  • Notifications by deliveryPartnerId + createdAt (DESC)"
    echo "  • Earnings by deliveryPartnerId + date (DESC)"
    echo "  • Earnings by vendorId + date (DESC)"
    echo "  • Appointments by userId + appointmentDate"
    echo "  • Appointments by doctorId + appointmentDate"
    echo "  • Analytics by userId + date (DESC)"
    echo "  • Analytics by vendorId + date (DESC)"
    echo "  • Health insights by userId + createdAt (DESC)"
    echo "  • Bookmarks by userId + bookmarkedAt (DESC)"
    echo "  • Chatbot by userId + timestamp (DESC)"
    echo "  • Locations by userId + timestamp (DESC)"
    echo "  • Locations by deliveryPartnerId + timestamp (DESC)"
    echo ""
    echo "⏳ Note: Index creation may take a few minutes to complete."
    echo "You can monitor progress in the Firebase Console:"
    echo "https://console.firebase.google.com/project/hercomfortapp/firestore/indexes"
else
    echo "❌ Failed to deploy indexes. Please check your Firebase configuration."
    exit 1
fi 