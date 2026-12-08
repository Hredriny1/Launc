package com.byparad1st.launcher.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.akexorcist.roundcornerprogressbar.RoundCornerProgressBar;
import com.byparad1st.game.R;
import com.byparad1st.launcher.other.Utils;
import com.hzy.libp7zip.P7ZipApi;
import com.liulishuo.filedownloader.BaseDownloadTask;
import com.liulishuo.filedownloader.FileDownloadSampleListener;
import com.liulishuo.filedownloader.FileDownloader;

import java.io.File;
import java.util.Formatter;

public class LoaderActivity extends AppCompatActivity {
    private static final String CACHE_URL = "https://www.dropbox.com/scl/fi/loe4amuln8055gum6fll3/BlackRussia.zip?rlkey=t55o1tt6jbeu9nkmqtjmzuxkx&st=bn3o4m84&dl=1";
    private static final String GAME_DIR_NAME = "LUXRUSSIA";
    private static final String GAME_MARKER = "texdb/gta3.img";

    RoundCornerProgressBar progressbar;
    File folder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.fragment_loader);
        FileDownloader.setup(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        startDownload();
    }

    public void startDownload() {
        folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File archive = new File(folder, "BlackRussia.zip");
        createDownloadTask(CACHE_URL, archive.getAbsolutePath()).start();
    }

    private BaseDownloadTask createDownloadTask(String url, String path) {
        return FileDownloader.getImpl().create(url)
                .setPath(path, false)
                .setCallbackProgressTimes(100)
                .setMinIntervalUpdateSpeed(100)
                .setListener(new FileDownloadSampleListener() {
                    @Override
                    protected void pending(BaseDownloadTask task, int soFarBytes, int totalBytes) {
                        super.pending(task, soFarBytes, totalBytes);
                    }

                    @Override
                    protected void progress(BaseDownloadTask task, int soFarBytes, int totalBytes) {
                        super.progress(task, soFarBytes, totalBytes);
                        long progressPercent = soFarBytes * 100L / totalBytes;
                        RoundCornerProgressBar progressbar = findViewById(R.id.progress_bar);
                        TextView textprogress = findViewById(R.id.loading_percent);
                        TextView textloading = findViewById(R.id.loading_text);
                        textloading.setText("Идёт загрузка игры...");
                        textprogress.setText(new Formatter().format("%s из %s", new Object[]{Utils.bytesIntoHumanReadable(soFarBytes), Utils.bytesIntoHumanReadable(totalBytes)}).toString());
                        progressbar.setProgress((int) progressPercent);
                    }

                    @Override
                    protected void error(BaseDownloadTask task, Throwable e) {
                        super.error(task, e);
                        Toast.makeText(getApplicationContext(), "Произошла ошибка начните заново установку", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(LoaderActivity.this, MainActivity.class));
                    }

                    @Override
                    protected void connected(BaseDownloadTask task, String et, boolean isContinue, int soFarBytes, int totalBytes) {
                        super.connected(task, et, isContinue, soFarBytes, totalBytes);
                    }

                    @Override
                    protected void paused(BaseDownloadTask task, int soFarBytes, int totalBytes) {
                        super.paused(task, soFarBytes, totalBytes);
                    }

                    @Override
                    protected void completed(BaseDownloadTask task) {
                        super.completed(task);
                        TextView textprogress = findViewById(R.id.loading_percent);
                        TextView textloading = findViewById(R.id.loading_text);
                        textloading.setText("Идёт распаковка файлов игры...");
                        textprogress.setText("2/2");
                        UnZipCache();
                    }

                    @Override
                    protected void warn(BaseDownloadTask task) {
                        super.warn(task);
                    }
                });
    }

    public void UnZipCache() {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File archive = new File(downloads, "BlackRussia.zip");
        File staging = new File(downloads, "cache_extract_tmp");
        File gameDirectory = new File(Environment.getExternalStorageDirectory(), GAME_DIR_NAME);

        new Thread(() -> {
            Utils.delete(staging);
            boolean extracted = staging.mkdirs()
                    && P7ZipApi.executeCommand(String.format("7z x '%s' '-o%s' -aoa", archive.getAbsolutePath(), staging.getAbsolutePath())) == 0;

            File extractedGameRoot = extracted ? findGameRoot(staging, 5) : null;
            if (extractedGameRoot != null) {
                Utils.delete(gameDirectory);
                extractedGameRoot.renameTo(gameDirectory);
            }

            boolean installed = new File(gameDirectory, GAME_MARKER).isFile();
            Utils.delete(staging);
            Utils.delete(archive);
            Utils.delete(new File(archive.getAbsolutePath() + ".temp"));

            runOnUiThread(() -> {
                if (installed) {
                    afterDownload();
                } else {
                    Toast.makeText(this, "Не удалось найти texdb/gta3.img в архиве игры", Toast.LENGTH_LONG).show();
                    startActivity(new Intent(LoaderActivity.this, MainActivity.class));
                }
            });
        }).start();
    }

    private File findGameRoot(File directory, int depthRemaining) {
        if (directory == null || !directory.isDirectory() || depthRemaining < 0) {
            return null;
        }
        if (new File(directory, GAME_MARKER).isFile()) {
            return directory;
        }
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isDirectory()) {
                    File match = findGameRoot(child, depthRemaining - 1);
                    if (match != null) {
                        return match;
                    }
                }
            }
        }
        return null;
    }

    public void afterDownload() {
        Toast.makeText(this, "Игра успешно установлена!", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class));
    }
}
