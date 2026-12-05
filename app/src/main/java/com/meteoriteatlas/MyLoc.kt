package com.meteoriteatlas

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import org.osmdroid.util.GeoPoint

/** Own GPS reader: listens to every available provider (gps, network, passive) and keeps the best fix. */
class MyLoc(private val ctx:Context,private val onFix:(Location)->Unit):LocationListener {
 private val lm=ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
 var lastFix:Location?=null
 private var started=false
 val myLocation:GeoPoint? get()=lastFix?.let{GeoPoint(it.latitude,it.longitude)}

 /** true if at least one location source is switched on in the phone. */
 fun enabled():Boolean=try{
  lm.isProviderEnabled(LocationManager.GPS_PROVIDER)||lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
 }catch(_:Exception){false}

 @SuppressLint("MissingPermission")
 fun start(){
  if(started)return
  var any=false
  for(p in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER,LocationManager.PASSIVE_PROVIDER)){
   try{
    if(p!=LocationManager.PASSIVE_PROVIDER&&!lm.isProviderEnabled(p))continue
    lm.requestLocationUpdates(p,1000L,0f,this,Looper.getMainLooper())
    any=true
    val l=lm.getLastKnownLocation(p)
    if(l!=null)accept(l)
   }catch(_:SecurityException){}catch(_:Exception){}
  }
  started=any
 }

 fun stop(){
  try{lm.removeUpdates(this)}catch(_:Exception){}
  started=false
 }

 private fun accept(l:Location){
  val o=lastFix
  val better=o==null||l.provider==o.provider||l.accuracy<=o.accuracy||l.time-o.time>15000||o.provider==LocationManager.NETWORK_PROVIDER&&l.provider==LocationManager.GPS_PROVIDER
  if(better){lastFix=l;onFix(l)}
 }

 override fun onLocationChanged(l:Location){accept(l)}
 @Deprecated("old API") override fun onStatusChanged(p:String?,s:Int,e:Bundle?){}
 override fun onProviderEnabled(p:String){stop();start()}
 override fun onProviderDisabled(p:String){stop();start()}
}
