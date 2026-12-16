package com.tvstyle.app;

import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ComponentInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Bundle;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import static org.junit.Assert.*;

/** Validate the built package, including disabled components and activity aliases. */
@RunWith(RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk={34,35}, qualifiers="vi-rVN-w960dp-h540dp-land-television-xhdpi")
public class Package221Test {
    private static final String APP="com.tvstyle.app";
    private static final String WALLPAPER="tv.projectivy.plugin.WALLPAPER_PROVIDER";
    private static final String UUID="cdc0271d-4af0-418c-a072-c98331e57279";
    private Application app;
    private PackageManager pm;
    private PackageInfo info;

    @Before public void setUp() throws Exception {
        app=RuntimeEnvironment.getApplication();
        pm=app.getPackageManager();
        info=pm.getPackageInfo(APP,PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES
                | PackageManager.GET_PROVIDERS | PackageManager.GET_RECEIVERS | PackageManager.GET_PERMISSIONS
                | PackageManager.GET_CONFIGURATIONS | PackageManager.GET_META_DATA
                | PackageManager.MATCH_DISABLED_COMPONENTS);
    }

    private static void only(ComponentInfo[] components, String suffix) {
        assertNotNull(components);
        assertEquals(Arrays.toString(components),1,components.length);
        assertEquals(APP+suffix,components[0].name);
        assertTrue(components[0].enabled);
    }

    @Test public void launchersOpenPreview() {
        assertEquals(APP,app.getPackageName());
        assertEquals("2.21-public",info.versionName);
        assertEquals(33L,info.getLongVersionCode());
        assertEquals("TV Style",pm.getApplicationLabel(info.applicationInfo).toString());
        only(info.activities,".Preview");
        assertTrue(info.activities[0].exported);
        assertTrue(info.receivers==null || info.receivers.length==0);
        for (String category : new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}) {
            Intent intent=new Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(APP);
            // Launcher filters have MAIN and LAUNCHER, not CATEGORY_DEFAULT.
            List<ResolveInfo> entries=pm.queryIntentActivities(intent,0);
            assertEquals(category,1,entries.size());
            assertEquals(APP,entries.get(0).activityInfo.packageName);
            assertEquals(APP+".Preview",entries.get(0).activityInfo.name);
            Intent open=Intent.CATEGORY_LAUNCHER.equals(category)
                    ? pm.getLaunchIntentForPackage(APP) : pm.getLeanbackLaunchIntentForPackage(APP);
            assertNotNull(category,open);
            assertEquals(category,new ComponentName(APP,APP+".Preview"),open.getComponent());
        }
    }

    @Test public void noMicrophoneOrKeyFilter() {
        List<String> permissions=Arrays.asList(info.requestedPermissions);
        assertTrue(permissions.contains("android.permission.INTERNET"));
        assertTrue(permissions.contains("android.permission.ACCESS_COARSE_LOCATION"));
        assertTrue(permissions.contains("android.permission.READ_MEDIA_IMAGES"));
        assertFalse(permissions.contains("android.permission.RECORD_AUDIO"));
        assertFalse(permissions.contains("android.permission.BIND_ACCESSIBILITY_SERVICE"));
        if (info.reqFeatures!=null) for (var feature:info.reqFeatures)
            assertNotEquals("android.hardware.microphone",feature.name);
        for (String action : new String[]{"android.accessibilityservice.AccessibilityService",
                "android.speech.RecognitionService","android.service.voice.VoiceInteractionService"}) {
            assertTrue(action,pm.queryIntentServices(new Intent(action).setPackage(APP),0).isEmpty());
        }
    }

    @Test public void noSearchRegistrationOrCommandRoutes() {
        String authority=APP+".search";
        assertNull(pm.resolveContentProvider(authority,0));
        Bundle appData=info.applicationInfo.metaData;
        assertTrue(appData==null || !appData.containsKey("android.app.default_searchable"));
        for (var activity:info.activities) {
            Bundle data=activity.metaData;
            assertTrue(data==null || (!data.containsKey("android.app.searchable")
                    && !data.containsKey("android.app.default_searchable")));
        }
        for (String action : new String[]{APP+".action.SHOW_VOICE",Intent.ACTION_SEARCH,
                Intent.ACTION_ASSIST,"android.intent.action.VOICE_ASSIST","android.speech.action.WEB_SEARCH",
                "android.media.action.MEDIA_PLAY_FROM_SEARCH","android.media.action.VIDEO_PLAY_FROM_SEARCH",
                "android.intent.action.MEDIA_SEARCH"}) {
            assertTrue(action,pm.queryIntentActivities(new Intent(action).setPackage(APP),0).isEmpty());
        }
        for (String path : new String[]{"/find","/channel/vtv1","/player"}) {
            Intent route=new Intent(Intent.ACTION_VIEW,Uri.parse("content://"+authority+path)).setPackage(APP);
            assertTrue(path,pm.queryIntentActivities(route,0).isEmpty());
            assertTrue(path,pm.queryIntentActivities(route.addCategory(Intent.CATEGORY_VOICE),0).isEmpty());
        }
    }

    @Test public void projectivyPluginAndImageGrants() throws Exception {
        only(info.services,".WeatherService");
        only(info.providers,".ImageProvider");
        ResolveInfo resolved=pm.resolveService(new Intent(WALLPAPER).setPackage(APP),0);
        assertNotNull(resolved);
        assertEquals(APP+".WeatherService",resolved.serviceInfo.name);
        ServiceInfo service=pm.getServiceInfo(new ComponentName(APP,APP+".WeatherService"),
                PackageManager.GET_META_DATA);
        assertTrue(service.exported);
        assertNotNull(service.metaData);
        assertEquals(UUID,service.metaData.getString("uuid"));
        assertEquals(1,service.metaData.getInt("apiVersion"));
        assertEquals(".Preview",service.metaData.getString("settingsActivity"));
        ProviderInfo image=pm.resolveContentProvider(APP+".images",0);
        assertNotNull(image);
        assertEquals(APP+".ImageProvider",image.name);
        assertTrue(image.grantUriPermissions);
        assertFalse(image.exported);
    }
}
