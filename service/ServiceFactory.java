package tvmis_villegas.service;

/**
 * Central service factory. MainApp bootstraps services once here; panels
 * obtain services through static getters. This avoids passing constructor
 * arguments through every panel while keeping UI separated from DAOs.
 */
public class ServiceFactory {

    private static ViolatorService violatorService;
    private static VehicleService vehicleService;
    private static ViolationService violationService;
    private static PaymentService paymentService;
    private static UserService userService;
    private static PersonnelService personnelService;
    private static RoleService roleService;
    private static ViolationTypeService violationTypeService;
    private static ArchiveService archiveService;
    private static TopPermitService topPermitService;
    private static ActivityLogService activityLogService;

    private ServiceFactory() {
        // utility class
    }

    public static synchronized void init() {
        tvmis_villegas.dao.ViolatorDao violatorDao = new tvmis_villegas.dao.ViolatorDaoImpl();
        tvmis_villegas.dao.VehicleDao vehicleDao = new tvmis_villegas.dao.VehicleDaoImpl();
        tvmis_villegas.dao.ViolationDao violationDao = new tvmis_villegas.dao.ViolationDaoImpl();
        tvmis_villegas.dao.PaymentDao paymentDao = new tvmis_villegas.dao.PaymentDaoImpl();
        tvmis_villegas.dao.UserDao userDao = new tvmis_villegas.dao.UserDaoImpl();
        tvmis_villegas.dao.PersonnelDao personnelDao = new tvmis_villegas.dao.PersonnelDaoImpl();
        tvmis_villegas.dao.RoleDao roleDao = new tvmis_villegas.dao.RoleDaoImpl();
        tvmis_villegas.dao.ViolationTypeDao violationTypeDao = new tvmis_villegas.dao.ViolationTypeDaoImpl();
        tvmis_villegas.dao.ArchiveDao archiveDao = new tvmis_villegas.dao.ArchiveDaoImpl();
        tvmis_villegas.dao.TopPermitDao topPermitDao = new tvmis_villegas.dao.TopPermitDaoImpl();
        tvmis_villegas.dao.ActivityLogDao activityLogDao = new tvmis_villegas.dao.ActivityLogDaoImpl();

        violatorService    = new ViolatorServiceImpl(violatorDao);
        vehicleService     = new VehicleServiceImpl(vehicleDao);
        violationService   = new ViolationServiceImpl(violationDao);
        paymentService     = new PaymentServiceImpl(paymentDao);
        userService        = new UserServiceImpl(userDao);
        personnelService   = new PersonnelServiceImpl(personnelDao);
        roleService        = new RoleServiceImpl(roleDao);
        violationTypeService = new ViolationTypeServiceImpl(violationTypeDao);
        archiveService     = new ArchiveServiceImpl(archiveDao);
        topPermitService   = new TopPermitServiceImpl(topPermitDao);
        activityLogService = new ActivityLogServiceImpl(activityLogDao);
    }

    public static ViolatorService getViolatorService() { return violatorService; }
    public static VehicleService getVehicleService() { return vehicleService; }
    public static ViolationService getViolationService() { return violationService; }
    public static PaymentService getPaymentService() { return paymentService; }
    public static UserService getUserService() { return userService; }
    public static PersonnelService getPersonnelService() { return personnelService; }
    public static RoleService getRoleService() { return roleService; }
    public static ViolationTypeService getViolationTypeService() { return violationTypeService; }
    public static ArchiveService getArchiveService() { return archiveService; }
    public static TopPermitService getTopPermitService() { return topPermitService; }
    public static ActivityLogService getActivityLogService() { return activityLogService; }
}
