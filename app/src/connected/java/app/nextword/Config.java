package app.nextword;

/** The two repositories are set in gradle.properties, so nobody's names are in the code. */
final class Config {
    private static final String API = "https://api.github.com/repos/";
    /** Holds the editions and pages. The app only needs to read it. */
    static final String NEWS = API + BuildConfig.NEWS_REPO;
    /** The reader's ticks and quiz answers. Must be private. */
    static final String PROGRESS = API + BuildConfig.PROGRESS_REPO;
    private static final String NEW_KEY = "https://github.com/settings/personal-access-tokens/new?expires_in=366&name=";
    static final String NEW_NEWS_KEY = NEW_KEY + "Next+Word+newsletter&description=Lets+the+app+read+editions&contents=read";
    static final String NEW_PROGRESS_KEY = NEW_KEY + "Next+Word+progress&description=Lets+the+app+save+progress&contents=write";
    /** "owner/name" without the owner. */
    static String name(String repo) { return repo.substring(repo.lastIndexOf('/') + 1); }
    private Config() {}
}
