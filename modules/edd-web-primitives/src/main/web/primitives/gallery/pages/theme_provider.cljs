(ns web.primitives.gallery.pages.theme-provider
  (:require
   [web.primitives.gallery.example :refer-macros [example]]
   [web.primitives.gallery.page :as page]
   [web.primitives.inputs.core :refer [RawButton RawCheckbox RawNumberField RawSwitch RawTextField]]
   [web.primitives.lab.core :refer [RawAlert]]
   [web.primitives.styles :as styles]
   [web.primitives.surfaces.core :refer [RawCard]]
   [web.primitives.utils.core :refer [RawThemeProvider]]))

(def ^:private props-doc
  [{:name :theme :type "map | JS theme" :default "nil"
    :doc  "An MUI theme map, merged onto edd-base; nil or {} is plain MUI. web.primitives.styles/theme is the edd look. A createTheme result is used as is."}
   {:name :defaultMode :type "\"light\" | \"dark\" | \"system\"" :default "—"
    :doc  "Passed to MUI ThemeProvider with every other prop."}])

(def ^:private outlined-look
  {:palette    {:primary   {:main "#6d28d9"}
                :secondary {:main "#be185d"}}
   :shape      {:borderRadius 2}
   :components {:MuiTextField    {:defaultProps {:variant "outlined" :size "small"}}
                :MuiCard         {:defaultProps {:variant "outlined"}}
                :MuiButton       {:defaultProps {:disableElevation true}}
                :EddChoiceButton {:styleOverrides {:root {:borderRadius 2}}}}})

(def ^:private dark-look
  (assoc-in outlined-look [:palette :mode] "dark"))

(defn- sampler [variant]
  [RawCard {:el-id  (page/el :theme-provider variant :card)
            :header {:title "Sampler"}}
   [:div {:style {:display "grid" :gap 16}}
    [RawTextField {:el-id (page/el :theme-provider variant :text) :label "Text" :value "value"}]
    [RawTextField {:el-id (page/el :theme-provider variant :read-only) :label "Read only" :value "fixed"
                   :read-only-with-underline true}]
    [RawNumberField {:el-id (page/el :theme-provider variant :negative) :label "Balance" :default-value -12345
                     :read-only true :read-only-with-red-number-color true}]
    [RawCheckbox {:el-id (page/el :theme-provider variant :checkbox) :label "Checkbox" :checked true}]
    [RawSwitch {:el-id (page/el :theme-provider variant :switch) :label "Switch" :checked true}]
    [RawAlert {:el-id (page/el :theme-provider variant :alert) :severity "info"} "Alert"]
    [RawButton {:el-id (page/el :theme-provider variant :button) :variant "contained"} "Button"]]])

(defn register! []
  (page/register!
   {:id    :theme-provider
    :group "Utils"
    :title "Theme provider"
    :doc   "Applies an MUI theme to its children. Primitives carry no look of their own: the same components follow whatever theme wraps them."
    :props props-doc
    :variants
    [(example {:id :custom :title "Custom palette"}
              [RawThemeProvider {:theme {:palette {:primary {:main "#6d28d9"}}}}
               [RawButton {:el-id (page/el :theme-provider :custom) :variant "contained"}
                "Themed"]])

     (example {:id :no-look :title "No theme"}
              [RawThemeProvider {}
               [sampler :no-look]])

     (example {:id :default-look :title "edd look"}
              [RawThemeProvider {:theme styles/theme}
               [sampler :default-look]])

     (example {:id :outlined-look :title "Own look"}
              [RawThemeProvider {:theme outlined-look}
               [sampler :outlined-look]])

     (example {:id :dark-look :title "Own look, dark"}
              [RawThemeProvider {:theme dark-look}
               [sampler :dark-look]])]}))
