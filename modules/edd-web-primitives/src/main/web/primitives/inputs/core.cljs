(ns web.primitives.inputs.core
  (:require [re-frame.core :as rf]
            [reagent.core :as r]

            ["@mui/material/FormControl" :default FormControl]
            ["@mui/material/FormLabel" :default FormLabel]
            ["@mui/material/FormControlLabel" :default FormControlLabel]
            ["@mui/material/Select" :default Select]
            ["@mui/material/Switch" :default Switch]
            ["@mui/material/Button" :default Button]
            ["@mui/material/InputAdornment" :default InputAdornment]
            ["@mui/material/Fab" :default Fab]
            ["@mui/material/Zoom" :default Zoom]
            ["@mui/material/IconButton" :default IconButton]
            ["@mui/material/Checkbox" :default Checkbox]
            ["@mui/material/RadioGroup" :default RadioGroup]
            ["@mui/material/Radio" :default Radio]
            ["@mui/material/MenuItem" :default MenuItem]
            ["@mui/material/InputLabel" :default InputLabel]
            ["@mui/material/FormHelperText" :default FormHelperText]
            ["@mui/material/Slider" :default Slider]
            ["@mui/material/styles" :refer [useTheme]]

            ["react" :as react]
            ["@mui/x-date-pickers/AdapterDateFns" :refer [AdapterDateFns]]
            ["@mui/x-date-pickers" :refer [LocalizationProvider DesktopDatePicker MobileTimePicker]]
            ["moment" :as moment]
            ["react-dropzone" :default Dropzone]
            [goog.object :as gobj]

            [web.primitives.layout.core :refer [RawGrid]]
            [web.primitives.inputs.utils :as utils]
            [web.primitives.inputs.model :as model]
            [web.primitives.utils :as shared-utils]
            [web.primitives.formatting.core :as formatting]
            [clojure.string :as string]

            [cljs.pprint :as pprint]))

(def ^:private underline-class "EddInput-underline")

(def ^:private negative-class "EddInput-negative")

(defn- input-class-name [{:keys [read-only-with-underline read-only-with-red-number-color]}]
  (let [class-names
        (cond-> []
          read-only-with-underline        (conj underline-class)
          read-only-with-red-number-color (conj negative-class))]
    (when (seq class-names)
      (string/join " " class-names))))

(def ^:private two-value-switch
  (shared-utils/edd-styled Switch "EddTwoValueSwitch"))

(def ^:private choice-button
  (shared-utils/edd-styled Button "EddChoiceButton"))

(defn- with-themed-variant [props ^js theme]
  (let [themed-variant
        (gobj/getValueByKeys theme "components" "MuiPickersTextField" "defaultProps" "variant")

        variant-path
        [:slotProps :textField :variant]]
    (if (and (some? themed-variant)
             (nil? (get-in props variant-path)))
      (assoc-in props variant-path themed-variant)
      props)))

(defn- themed-picker [{:keys [picker props]}]
  [:> picker (with-themed-variant props (useTheme))])

(def ^:private settle-ms
  "How long after the last key a controlled field waits for its owner before
   it shows the owner's `:value` again (an owner may refuse what was typed)."
  400)

(defn shown-text
  "What a controlled text field shows for the owner's `value`. `typing` is
   {:before text :reported #{texts} :latest text} for the keys typed since
   the owner last agreed, or nil. The owner renders a moment after each key,
   so a `value` that is the text before those keys, or one reported on the
   way, is the owner catching up and must not overwrite what was typed since.
   Any other `value` is the owner's own change and wins."
  [typing value]
  (if (and typing
           (not= value (:latest typing))
           (or (= value (:before typing))
               (contains? (:reported typing) value)))
    (:latest typing)
    value))

(defn typed
  "`typing` after the field reported `text` while its owner's value is `value`."
  [typing value text]
  {:before   (if typing (:before typing) value)
   :reported (conj (or (:reported typing) #{}) text)
   :latest   text})

(defn- typed-text-field*
  [{:keys [value on-change] :as props}]
  (let [[_ render!]
        (react/useState 0)

        typing
        (react/useRef nil)

        timer
        (react/useRef nil)

        text
        (shown-text (.-current typing) value)

        settle!
        (fn []
          (set! (.-current typing) nil)
          (render! inc))]
    (react/useEffect
     (fn []
       (when (= text value)
         (set! (.-current typing) nil))
       js/undefined))
    (react/useEffect
     (fn []
       #(js/clearTimeout (.-current timer)))
     #js [])
    [utils/adapted-text-field
     (assoc props
            :value text
            :on-change (fn [event]
                         (on-change event)
                         (set! (.-current typing)
                               (typed (.-current typing) value (.. event -target -value)))
                         (js/clearTimeout (.-current timer))
                         (set! (.-current timer) (js/setTimeout settle! settle-ms))
                         (render! inc)))]))

(defn- typed-text-field
  "A text field with a controlled `:value` that keeps every key: it shows its
   own text while the owner's value is still on its way."
  [props]
  [:f> typed-text-field* props])

(defn RawTextField
  [{:keys [prefix suffix read-only read-only-with-underline input-props InputProps FormHelperTextProps]
    :or   {read-only                false
           read-only-with-underline false}
    :as   props}]
  (let [base-slot-props (:slotProps props {})
        merged-input-slot-props (merge
                                 {}
                                 (:input base-slot-props)
                                 input-props
                                 InputProps
                                 (when (or read-only read-only-with-underline)
                                   {:readOnly  true
                                    :className (input-class-name props)})

                                 (when (some? prefix)
                                   {:startAdornment (r/as-element
                                                     [:> InputAdornment {:position "start"} prefix])})

                                 (when (some? suffix)
                                   {:endAdornment (r/as-element
                                                   [:> InputAdornment {:position "end"} suffix])}))]
    [(if (contains? props :value) typed-text-field utils/adapted-text-field)
     (merge {:full-width true}
            (shared-utils/with-el-id-as-id
              (dissoc props :transform-func :read-only-with-underline :input-props :InputProps :FormHelperTextProps))
            {:slotProps (merge
                         {}
                         (when (some? merged-input-slot-props)
                           {:input merged-input-slot-props})
                         (when (some? FormHelperTextProps)
                           {:formHelperText FormHelperTextProps})
                         base-slot-props)}

            {:on-change (fn [event] (utils/handle-input-change event
                                                               (get props :on-change
                                                                    (fn [] (println "BLL")))
                                                               (get props :transform-func (fn [val] val))))})]))

(defn switch-with-two-values [{:keys [id label-placement disabled left-label left-value right-label right-value value]
                               :or   {label-placement "end" disabled false} :as props}]
  (if (and (some? left-value) (some? right-value) (some? value))
    [:> FormControlLabel
     {:control
      (r/as-element
       [:> FormControlLabel
        {:control
         (r/as-element
          [:> two-value-switch (merge
                                (utils/clean-switch-props (shared-utils/with-el-id-as-id props))
                                {:checked   (= right-value value)
                                 :on-change #(utils/handle-switcher-change
                                              {:left-value  left-value
                                               :right-value right-value
                                               :value       value
                                               :callback    (get props :on-change
                                                                 (fn [] (println "BLL")))})})])
         :label           left-label
         :className       "EddTwoValueSwitch-label"
         :disabled        disabled
         :label-placement "start"}])
      :label           right-label
      :disabled        disabled
      :label-placement label-placement}]
    (throw
     (js/Error. (str "For switcher with id: \"" id
                     "\" and labels: \"" left-label "\" and \"" right-label
                     "\" expected value is \""
                     left-value "\" or \"" right-value
                     "\" but got \"" (if (nil? value) "nil" value) "\"")))))

(defn RawSwitch
  [{:keys [label label-placement disabled left-label right-label]
    :or   {label-placement "end" disabled false label ""} :as props}]
  (if (and (some? left-label) (some? right-label))
    (switch-with-two-values props)

    [:> FormControlLabel
     {:control         (r/as-element [:> Switch (utils/clean-switch-props (shared-utils/with-el-id-as-id props))])
      :label           label
      :disabled        disabled
      :label-placement label-placement}]))

(defn- select-option [option]
  (if (map? option)
    option
    {:value option :label option}))

(defn RawSelect
  [{:keys [id options value on-change]
    :or   {id ::simple-select}
    :as   props}]
  (let [options
        (map select-option options)

        default
        (:value (first options))]
    [:> Select
     (merge
      {:id           id
       :value        (or value default)
       :defaultValue default
       :children     (for [{option-value :value label :label} options]
                       (r/as-element [:> MenuItem {:key (str option-value) :value option-value} label]))}
      (shared-utils/with-el-id-as-id (dissoc props :options))
      {:on-change    (fn [^js event]
                       (on-change (.. event -target -value)))})]))

(defn RawFormSelect [{:keys [id el-id input-label required required? helper-text
                             read-only-with-underline read-only]
                      :or   {read-only-with-underline false read-only false} :as props}]
  (let [required? (or required required?)

        id
        (or (shared-utils/el-id->string el-id) id)

        props
        (dissoc props :el-id)]
    [:> FormControl
     (merge
      {:id          (str id "-form-control")
       :no-validate true
       :full-width  true}
      (dissoc props :id :input-label :render-value :on-change :value :children :helper-text :read-only-with-underline :read-only)
      (when (or read-only read-only-with-underline)
        {:read-only true}))
     [:> InputLabel
      {:id       (str id "-label")
       :required required?}
      input-label]
     [:> Select
      (merge
       {:id         (str id "-select")
        :labelId    (str id "-label")
        :label      input-label
        :readOnly   (or read-only read-only-with-underline)
        :className  (input-class-name props)
        :inputProps {:hidden true}}
       (dissoc props :id :input-label :full-width :required :disabled :helper-text :read-only-with-underline :read-only))]
     (when helper-text
       [:> FormHelperText helper-text])]))

(defn RawChoiceButton
  [props]
  [:> choice-button
   (shared-utils/with-el-id-as-testid props)
   (:label props)])

(defn parse-iso-date [value]
  (.toDate (moment value "YYYY-MM-DD")))

(defn valid-iso-date-string? [value]
  (and (string? value)
       (not (string/blank? value))
       (.isValid (moment value "YYYY-MM-DD"))))

(defn controlled-picker-value [value]
  (if (valid-iso-date-string? value)
    (parse-iso-date value)
    nil))

(defn shown-picker-value
  "What the picker shows. While the user edits, MUI's own date stays until the
   `value` prop catches up with the last value reported to `on-change`: the
   prop it had before the edit, or an earlier report arriving late, would make
   MUI reset the sections being typed. A half typed (invalid) date is shown as
   nil, which MUI treats as unchanged; handing it back the Invalid Date resets
   the sections (NaN never equals NaN). Any other prop is an outside change."
  [edit value]
  (let [{:keys [before reported latest date] :as current}
        @edit]
    (cond
      (nil? current)
      (controlled-picker-value value)

      (and (contains? current :latest) (= value latest))
      (do
        (vreset! edit nil)
        (controlled-picker-value value))

      (or (= value before) (contains? reported value))
      (when (and date (not (js/isNaN (.getTime date))))
        date)

      :else
      (do
        (vreset! edit nil)
        (controlled-picker-value value)))))

(defn- record-edit!
  [edit value date]
  (vswap! edit (fn [current]
                 (assoc (or current {:before value :reported #{}})
                        :date date))))

(defn- record-report!
  [edit iso]
  (vswap! edit (fn [current]
                 (assoc current
                        :reported (conj (:reported current) iso)
                        :latest iso))))

(defn RawDatePicker
  [{:keys [id el-id value label required error helper-text variant
           set-touched set-focused
           invalid? invalid-date-message
           minDate maxDate min-date max-date slotProps]
    :or   {id                   ::date-picker
           required             false
           set-touched          (fn [] (print "set-touched"))
           invalid-date-message "Invalid date"}
    :as   props}]
  (r/with-let [edit
               (volatile! nil)]
    (let [component-min-date (or minDate min-date "1900-01-01")
          component-max-date (or maxDate max-date "2099-12-31")

          id
          (or (shared-utils/el-id->string el-id) id)

          picker-props (dissoc props
                               :allowSameDateSelection
                               :clear-text
                               :clearText
                               :el-id
                               :error
                               :helper-text
                               :id
                               :invalid?
                               :invalid-date-message
                               :label
                               :mask
                               :max-date
                               :maxDate
                               :min-date
                               :minDate
                               :required
                               :set-focused
                               :set-touched
                               :slotProps
                               :value
                               :variant)

          shown
          (shown-picker-value edit value)]

      [:> LocalizationProvider
       {:dateAdapter AdapterDateFns}
       [:f> themed-picker
        {:picker DesktopDatePicker
         :props
         (merge
          picker-props
          {:format     "dd.MM.yyyy"
           :label      label
           :clearable  true
           :localeText {:clearButtonLabel "Clear"}

           :value shown

           :minDate
           (parse-iso-date component-min-date)

           :maxDate
           (parse-iso-date component-max-date)

           :error error

           :slotProps
           (merge
            {:textField
             (merge
              {:id          id
               :helper-text helper-text
               :required    required
               :on-blur     #(comp (set-touched) (set-focused false))}
              (when (some? variant)
                {:variant variant})
              (when invalid?
                {:helper-text invalid-date-message})
              (get-in props [:slotProps :textField] {}))
             :openPickerButton   {:id (str id :openPickerButton)}
             :switchViewButton   {:id (str id :switchViewButton)}
             :previousIconButton {:id (str id :previousIconButton)}
             :nextIconButton     {:id (str id :nextIconButton)}}

            (dissoc slotProps :textField))

           :on-close  #(comp (set-touched) (set-focused false))
           :on-change (fn [date]
                        (record-edit! edit value date)
                        (utils/handle-date-picker-date-change
                         (merge
                          {:component-min-date component-min-date
                           :component-max-date component-max-date
                           :set-focused        set-focused
                           :date               date}
                          props
                          {:on-change (fn [iso]
                                        (record-report! edit iso)
                                        (when-let [on-change (:on-change props)]
                                          (on-change iso)))})))})}]])))

(declare date-picker-state-id)

(defn date-picker-with-state
  [{:keys [on-invalid-hook]
    :or   {on-invalid-hook (fn [])}
    :as   props}]

  (r/with-let [uuid (str (random-uuid))
               date-picker-state-id (keyword (str ::date-picker-state- uuid))]
    (let [focused?
          @(rf/subscribe [::model/date-picker-focused? date-picker-state-id])

          touched?
          @(rf/subscribe [::model/date-picker-touched? date-picker-state-id])

          date-input-invalid?
          @(rf/subscribe [::model/date-input-invalid? date-picker-state-id])

          set-focused
          (fn [focused?]
            (rf/dispatch [::model/set-date-picker-focused date-picker-state-id focused?]))

          set-touched
          (fn [] (rf/dispatch [::model/set-date-picker-touched date-picker-state-id]))

          set-date-input-invalid
          (fn [invalid?]
            (doall
             (when (not= date-input-invalid? invalid?) (on-invalid-hook invalid?))
             (rf/dispatch [::model/set-date-input-invalid date-picker-state-id invalid?])))]

      [RawDatePicker
       (merge
        {:invalid?
         (utils/invalid-date?
          (merge
           {:touched?            touched?
            :focused?            focused?
            :date-input-invalid? date-input-invalid?}
           props))

         :set-focused            set-focused
         :set-touched            set-touched
         :set-date-input-invalid set-date-input-invalid}
        props)])))

(defn EddDatePicker
  [{:keys [id el-id label value read-only? read-only read-only-with-underline]
    :or   {read-only?               false
           read-only                false
           read-only-with-underline false}
    :as   props}]

  (if (or read-only? read-only read-only-with-underline)
    [RawTextField {:id                       (or (shared-utils/el-id->string el-id) id)
                   :read-only                (or read-only? read-only)
                   :read-only-with-underline read-only-with-underline
                   :label                    label
                   :value                    (utils/date-string->ui-view value)}]
    (date-picker-with-state props)))

(defn RawTimePicker
  [{:keys [id el-id slotProps] :as props}]
  (let [id
        (or (shared-utils/el-id->string el-id) id)

        text-field-props
        (merge {:id        id
                :fullWidth true}
               (:textField slotProps))]
    [:> LocalizationProvider
     {:dateAdapter AdapterDateFns}
     [:f> themed-picker
      {:picker MobileTimePicker
       :props  (merge
                {:ampm   false
                 :format "HH:mm"
                 :views  ["hours" "minutes"]}
                (dissoc props :id :el-id :slotProps)
                {:slotProps (assoc slotProps :textField text-field-props)})}]]))

(defn RawButton
  [{:keys [component href nativeButton] :as props} inner-text]
  [:> Button
   (cond-> (shared-utils/with-el-id-as-testid props)
     (and (nil? nativeButton)
          (or (some? component)
              (some? href)))
     (assoc :nativeButton false))
   inner-text])

(defn RawFab
  ([props icon]
   [:> Zoom {:in true :timeout 300}
    [:> Fab (shared-utils/with-el-id-as-testid props) icon]])

  ([props icon inner-text]
   [:> Zoom {:in true :timeout 300}
    [:> Fab (merge
             {:variant "extended"}
             (shared-utils/with-el-id-as-testid props)) icon inner-text]]))

(defn- icon-has-props? [icon]
  (let [props-index
        (if (= :> (first icon)) 2 1)]
    (map? (get icon props-index))))

(defn- sized-icon [icon size]
  (let [icon-props
        {:style {:width size :height size}}]
    (cond
      (nil? icon)                                  [RawGrid icon-props]
      (or (not (vector? icon)) (icon-has-props? icon)) icon
      :else                                        (conj icon icon-props))))

(defn RawIconButton
  [{:keys [size component href nativeButton] :or {size "medium"} :as props} icon]
  (let [size (if (= size "small") 20 24)
        with-testid (cond-> (shared-utils/with-el-id-as-testid props)
                      (and (nil? nativeButton)
                           (or (some? component)
                               (some? href)))
                      (assoc :nativeButton false))
        button-props (if (some? icon) with-testid (conj with-testid {:disabled true}))]
    [:> IconButton button-props (sized-icon icon size)]))

(declare icon-button-state-id)

(defn EddIconButton
  ([props icon]
   [RawIconButton props icon])

  ([props icon on-hover-icon]
   (r/with-let [uuid (str (random-uuid))
                icon-button-state-id (keyword (str "icon-button-state-" uuid))]
     (let [hovered? @(rf/subscribe [::model/icon-button-hovered? icon-button-state-id])]
       [RawIconButton
        (merge props
               {:on-mouse-enter #(rf/dispatch [::model/set-icon-button-hovered icon-button-state-id true])
                :on-mouse-leave #(rf/dispatch [::model/set-icon-button-hovered icon-button-state-id false])})
        (if hovered?
          on-hover-icon
          icon)]))))

(defn RawCheckbox
  [{:keys [label label-placement disabled on-change]
    :or   {label-placement "end" disabled false label ""} :as props}]
  [:> FormControlLabel
   {:control         (r/as-element
                      [:> Checkbox (shared-utils/with-el-id-as-id
                                     (dissoc props :label-placement :on-change))])

    :on-change       on-change
    :label           label
    :disabled        disabled
    :label-placement label-placement}])

(defn RawCheckboxControl [props]
  [:> Checkbox (shared-utils/with-el-id-as-id props)])

(defn RawRadio [props]
  [:> Radio (shared-utils/with-el-id-as-id props)])

(defn RawRadioGroup
  [{:keys [label children row]
    :or   {row false}
    :as   props}]
  [:> FormControl {}
   (when (and (some? label) (not (string/blank? label)))
     [:> FormLabel {} label])
   (into
    [:> RadioGroup (merge {:row row}
                          (shared-utils/with-el-id-as-testid
                            (-> props
                                (dissoc :children)
                                (dissoc :label))))]

    (for [item children]
      [:> FormControlLabel
       (merge
        {:control (r/as-element [:> Radio])}
        item)]))])

(defn RawNumberField
  [{:keys [prefix suffix read-only read-only-with-underline separator default-value amount-scaling
           read-only-with-red-number-color auto-focus]
    :or   {read-only                               false
           read-only-with-underline                false
           read-only-with-red-number-color         false
           amount-scaling                          "full"
           auto-focus                              false}
    :as   props}]
  (let [contains-comma-or-letter? (some? (re-matches #".*[A-Za-z\,].*" (str default-value)))
        formatting-func (get props :formatting-func)
        base-slot-props (:slotProps props)
        extra-input-slot-props (when
                                (or (some? (or prefix suffix)) read-only read-only-with-underline read-only-with-red-number-color)
                                 (merge
                                  {}
                                  (when (or read-only read-only-with-underline)
                                    {:readOnly true})

                                  {:className (input-class-name props)}

                                  (when (some? prefix)
                                    {:startAdornment (r/as-element
                                                      [:> InputAdornment {:position "start"} prefix])})

                                  (when (some? suffix)
                                    {:endAdornment (r/as-element
                                                    [:> InputAdornment {:position "end"} suffix])})))
        merged-slot-props (if (some? extra-input-slot-props)
                            (assoc (or base-slot-props {})
                                   :input
                                   (merge {}
                                          (:input base-slot-props)
                                          extra-input-slot-props))
                            base-slot-props)]
    [utils/adapted-text-field
     (merge
      {:full-width true
       :autoFocus  auto-focus}
      (shared-utils/with-el-id-as-id
        (dissoc props :formatting-func :read-only-with-underline :read-only-with-red-number-color))
      (when (some? merged-slot-props)
        {:slotProps merged-slot-props})
      {:default-value (cond
                        (and read-only contains-comma-or-letter?) default-value
                        (some? separator) (pprint/cl-format nil (str "~,,'" separator ":D") (/ default-value 100))
                        (some? formatting-func) (formatting-func default-value)
                        :else (formatting/format-number default-value amount-scaling))
       :on-change     (fn [event]
                        (utils/handle-input-change-with-number-formatting
                         event
                         (get props :on-change
                              (fn [] (println "BLL")))
                         formatting-func
                         separator))})]))

(defn RawPercentField
  [{:keys [prefix suffix read-only read-only-with-underline default-value auto-focus]
    :or   {read-only                false
           read-only-with-underline false
           auto-focus               false}
    :as   props}]
  (let [contains-percent-or-letter? (some? (re-matches #".*[A-Za-z\%].*" (str default-value)))
        base-slot-props (:slotProps props)
        merged-input-slot-props (merge
                                 {}
                                 (:input base-slot-props)
                                 (when (or read-only read-only-with-underline)
                                   {:readOnly  true
                                    :className (input-class-name props)})

                                 (when (some? prefix)
                                   {:startAdornment (r/as-element
                                                     [:> InputAdornment {:position "start"} prefix])})

                                 {:endAdornment (r/as-element
                                                 [:> InputAdornment {:position "end"} suffix])})]
    [utils/adapted-text-field
     (merge {:full-width true :autoFocus auto-focus}
            (shared-utils/with-el-id-as-id
              (dissoc props :transform-func :read-only-with-underline))
            {:slotProps {:input merged-input-slot-props}}

            {:on-change (fn [event] (utils/handle-input-change-with-percent-formatting event
                                                                                       (get props :on-change
                                                                                            (fn [] (println "BLL")))))}
            {:default-value (if (and read-only contains-percent-or-letter?)
                              default-value
                              (formatting/format-percent-without-percentage-sign default-value))})]))

(defn RawSlider [props]
  [:> Slider (shared-utils/with-el-id-as-id props)])

(defn- js->props [^js o]
  (into {}
        (for [k (js-keys o)]
          [(keyword k) (gobj/get o k)])))

(defn RawDropzone
  [{:keys [root-props input-props] :as props} & children]
  [:> Dropzone (dissoc props :el-id :root-props :input-props)
   (fn [^js state]
     (r/as-element
      (into
       [:div (merge (js->props (.getRootProps state))
                    (shared-utils/with-el-id-as-testid
                      (merge root-props (select-keys props [:el-id]))))
        [:input (merge (js->props (.getInputProps state)) input-props)]]
       children)))])
