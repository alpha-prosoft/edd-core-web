(ns edd.bootstrap
  (:gen-class)
  (:require [clojure.tools.logging :as log]
            [clojure.java.io :as io]
            [clojure.string :as string])
  (:import [java.io ByteArrayOutputStream FileOutputStream]
           [java.nio ByteBuffer]
           [java.nio.charset CharacterCodingException StandardCharsets]
           [java.util.zip ZipOutputStream ZipEntry ZipInputStream]
           [java.util HashSet]
           [java.nio.file Files]
           [java.nio.file.attribute PosixFilePermission]))

(def default-zip-name "project.zip")
(def default-zip-path (str "resources/"
                           default-zip-name))

(defn create-zip
  [& [{:keys [dir zip-path]
       :or {dir "templates/project/"
            zip-path default-zip-path}}]]
  (log/info "Packanging: " dir)
  (let [dir-file (io/file dir)
        files (file-seq dir-file)]
    (with-open [zip (ZipOutputStream.
                     (FileOutputStream.
                      (io/file zip-path)))]
      (doseq [file files]
        (let [entry (-> (.toPath dir-file)
                        (.relativize
                         (.toPath file))
                        (.toString))]
          (log/info "Checking file" entry " dir?: " (.isDirectory file))
          (when-not (.isDirectory file)
            (log/info "Adding file to zip: " entry)
            (with-open [in (io/input-stream file)]
              (.putNextEntry zip (ZipEntry. entry))
              (io/copy in zip))))))))

(defn read-bytes
  [stream]
  (let [out (ByteArrayOutputStream.)]
    (io/copy stream out)
    (.toByteArray out)))

(defn decode-utf8
  [bytes]
  (try
    (str (.decode (.newDecoder StandardCharsets/UTF_8)
                  (ByteBuffer/wrap bytes)))
    (catch CharacterCodingException _
      nil)))

(defn- make-executable
  [file]
  (let [perms
        (HashSet. [PosixFilePermission/OWNER_READ
                   PosixFilePermission/OWNER_WRITE
                   PosixFilePermission/OWNER_EXECUTE
                   PosixFilePermission/GROUP_READ
                   PosixFilePermission/GROUP_EXECUTE
                   PosixFilePermission/OTHERS_READ
                   PosixFilePermission/OTHERS_EXECUTE])]
    (Files/setPosixFilePermissions (.toPath file) perms)))

(defn- extract-entry
  [name bytes content-filter]
  (let [text
        (decode-utf8 bytes)

        file
        (io/file name)]
    (log/info "Extracting: " name)
    (when-let [dir (.getParentFile file)]
      (log/info "Creating dir: " (.getPath dir))
      (.mkdirs dir))
    (if text
      (spit name (content-filter name text))
      (io/copy bytes file))
    (when (string/ends-with? name ".sh")
      (log/info "Making executable")
      (make-executable file))))

(defn unzip
  [& [{:keys [target
              zip-file
              keep-entry?
              name-filter
              content-filter]
       :or {zip-file default-zip-name
            keep-entry? (constantly true)
            name-filter (fn [%] %)
            content-filter (fn [_name content] content)}}]]
  (with-open [zip (ZipInputStream. (io/input-stream
                                    (io/resource zip-file)))]
    (loop [entry (.getNextEntry zip)]
      (when (keep-entry? (.getName entry))
        (extract-entry (name-filter (str target "/" (.getName entry)))
                       (read-bytes zip)
                       content-filter))
      (when-let [next (.getNextEntry zip)]
        (recur next)))))

(def plain-theme-entry "src/projectname/theme.cljs")
(def edd-theme-suffix ".edd")
(def edd-theme-entry (str plain-theme-entry edd-theme-suffix))

(defn kept-entry?
  [edd-theme? entry]
  (let [left-out
        (if edd-theme? plain-theme-entry edd-theme-entry)]
    (not= left-out entry)))

(defn project-file-name
  [ns-name name]
  (let [without-suffix
        (if (string/ends-with? name edd-theme-suffix)
          (subs name 0 (- (count name) (count edd-theme-suffix)))
          name)]
    (string/replace without-suffix #"projectname" ns-name)))

(defn -main
  [& args]
  (let [options
        (set (filter #(string/starts-with? % "--") args))

        arguments
        (remove options args)

        action
        (first arguments)

        project-name
        (last arguments)

        ns-name
        (string/replace project-name #"-" "_")]
    (case action
      "create-project" (unzip {:target (second arguments)
                               :keep-entry? #(kept-entry? (contains? options "--theme") %)
                               :name-filter #(project-file-name ns-name %)
                               :content-filter (fn [name content]
                                                 (if (string/ends-with? name "index.html")
                                                   (string/replace content
                                                                   #"projectname"
                                                                   ns-name)
                                                   (string/replace content
                                                                   #"projectname"
                                                                   project-name)))})
      "package-project" (create-zip))))

(comment
  (create-zip)
  (let [project-name "bla2"
        project-ns "bllaa"]
    (unzip {:target project-name
            :filter-f (fn [%]
                        (string/replace % #"projectname" project-ns))}))
  (-main "project-1" "ns-1"))
