package infosecadventures.allsafe.challenges;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;

import infosecadventures.allsafe.R;

public class InsecureService extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_insecure_service, container, false);
        view.findViewById(R.id.start).setOnClickListener(v -> {
            if (ActivityCompat.checkSelfPermission(requireActivity(),
                    Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(requireActivity(),
                        new String[]{Manifest.permission.RECORD_AUDIO}, 1001);
                return;
            }

            // Start only our own non-exported service after obtaining microphone permission.
            requireActivity().startService(new Intent(requireActivity(), RecorderService.class));
        });
        return view;
    }
}
