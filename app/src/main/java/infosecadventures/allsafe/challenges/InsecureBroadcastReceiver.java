package infosecadventures.allsafe.challenges;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;

import infosecadventures.allsafe.R;
import infosecadventures.allsafe.utils.SnackUtil;

/** Deliver notes to a single internal receiver rather than enumerating other apps. */
public class InsecureBroadcastReceiver extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_insecure_broadcast_receiver, container, false);
        TextInputEditText note = view.findViewById(R.id.note);
        Button save = view.findViewById(R.id.save);
        save.setOnClickListener(v -> {
            String text = note.getText() == null ? "" : note.getText().toString().trim();
            if (text.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "The note field can't be empty!");
                return;
            }
            if (text.length() > 4000) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Note is too long.");
                return;
            }

            Intent intent = new Intent(requireContext(), NoteReceiver.class);
            intent.setAction(NoteReceiver.ACTION_PROCESS_NOTE);
            intent.putExtra(NoteReceiver.EXTRA_NOTE, text);
            requireContext().sendBroadcast(intent);
            SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Note submitted for private storage.");
        });
        return view;
    }
}
