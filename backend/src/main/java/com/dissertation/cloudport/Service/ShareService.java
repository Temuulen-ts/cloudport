package com.dissertation.cloudport.Service;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.dissertation.cloudport.Repository.ShareRepository;
import com.dissertation.cloudport.Repository.UserRepository;
import com.dissertation.cloudport.utils.ExceptionHandler;

@Service
public class ShareService {
    private final UserRepository userRepository;
    private final ShareRepository shareRepository;

    public ShareService(UserRepository userRepository, ShareRepository shareRepository) {
        this.userRepository = userRepository;
        this.shareRepository = shareRepository;
    }


    public void shareFileToTeam(String team_name, String file_name, String admin_email) throws ExceptionHandler {
        String user_id = userRepository.getUserIdByEmail(admin_email);
        boolean isTeamExists = shareRepository.isTeamExists(user_id, team_name);
        boolean isMember = shareRepository.isMember(user_id, team_name);

        if(!isTeamExists && !isMember)
            throw new ExceptionHandler("The Team Not Found");
        
        String team_id = shareRepository.getTeamIdByName(user_id,team_name);
        String file_id = shareRepository.getFileIdByFileName(file_name, user_id);
        boolean isAlreadyShared = shareRepository.isTeamShareExists(file_id, team_id);
        if(isAlreadyShared)
            throw new ExceptionHandler("The File Already Shared");

        shareRepository.shareFileToTeam(file_id, team_id);
    }


    public void shareFileToPerson(String owner_email, String file_name, String shared_with_email) throws ExceptionHandler {
        String owner_id = userRepository.getUserIdByEmail(owner_email);
        String file_id = shareRepository.getFileIdByFileName(file_name, owner_id);
        boolean shared_with_exists = userRepository.existsByEmail(shared_with_email);

        if (!shared_with_exists)
            throw new ExceptionHandler("The User Not Found");

        String shared_with_id = userRepository.getUserIdByEmail(shared_with_email);
        shareRepository.shareFile(owner_id, shared_with_id, file_id);
    }


    public List<Map<String, String>> getSharedFilesWithMe(String email) {
        String user_id = userRepository.getUserIdByEmail(email);
        return shareRepository.getSharedFilesWithMe(user_id);
    }
}
