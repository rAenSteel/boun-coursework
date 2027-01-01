cmake_minimum_required(VERSION 3.21)

project(flappybird VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(CMAKE_AUTOMOC ON)
set(CMAKE_AUTORCC ON)

include(GNUInstallDirs)

find_package(Qt6 REQUIRED COMPONENTS Widgets)

qt_standard_project_setup()

qt_add_executable(flappybird
    src/main.cpp
    src/mainwindow.cpp
    src/mainwindow.h
    src/gamewidget.cpp
    src/gamewidget.h
    src/pipepair.h
    src/constants.h
    resources.qrc
)

target_link_libraries(flappybird PRIVATE Qt6::Widgets)

# Show the usual warnings (they are not turned into errors).
if(CMAKE_CXX_COMPILER_ID MATCHES "GNU|Clang")
    target_compile_options(flappybird PRIVATE -Wall -Wextra)
endif()

install(TARGETS flappybird
    BUNDLE DESTINATION .
    RUNTIME DESTINATION ${CMAKE_INSTALL_BINDIR}
)
